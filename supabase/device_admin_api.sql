-- Device registry and PIN-protected administration for Расписание 8Б.
-- Run after schema.sql and pin_admin_api.sql in Supabase SQL Editor.

create table if not exists public.app_devices (
  device_id uuid primary key,
  device_name text not null,
  manufacturer text not null default '',
  model text not null default '',
  app_version text not null default '',
  first_seen timestamptz not null default now(),
  last_seen timestamptz not null default now(),
  is_banned boolean not null default false,
  ban_reason text,
  banned_until timestamptz,
  check (char_length(device_name) <= 120),
  check (char_length(app_version) <= 40)
);

-- Keep chat roles available on both fresh and already-existing installations.
alter table public.app_devices
  add column if not exists chat_role text not null default 'none',
  add column if not exists is_chat_admin boolean not null default false;
alter table public.app_devices
  drop constraint if exists app_devices_chat_role_check,
  add constraint app_devices_chat_role_check
    check (chat_role in ('none','vip','moderator','admin'));
create index if not exists app_devices_last_seen_idx on public.app_devices(last_seen desc);
alter table public.app_devices enable row level security;
revoke all on public.app_devices from anon, authenticated, public;

create table if not exists public.admin_audit_log (
  id bigint generated always as identity primary key,
  created_at timestamptz not null default now(),
  action text not null,
  device_id uuid,
  details text
);
alter table public.admin_audit_log enable row level security;
revoke all on public.admin_audit_log from anon, authenticated, public;

create or replace function public.admin_validate_pin(p_pin text)
returns jsonb language sql security definer set search_path = public
as $func$
  select jsonb_build_object('valid', public.admin_pin_valid(p_pin));
$func$;

create or replace function public.device_ping(
  p_device_id uuid, p_device_name text, p_manufacturer text,
  p_model text, p_app_version text
) returns jsonb language plpgsql security definer set search_path = public
as $$
declare d public.app_devices;
begin
  if p_device_id is null then raise exception 'Некорректный ID устройства'; end if;
  insert into public.app_devices(device_id, device_name, manufacturer, model, app_version)
  values (p_device_id, left(coalesce(p_device_name,'Android'),120),
          left(coalesce(p_manufacturer,''),80), left(coalesce(p_model,''),80),
          left(coalesce(p_app_version,''),40))
  on conflict (device_id) do update set
    device_name=excluded.device_name, manufacturer=excluded.manufacturer,
    model=excluded.model, app_version=excluded.app_version, last_seen=now()
  returning * into d;
  return jsonb_build_object('banned',
    d.is_banned and (d.banned_until is null or d.banned_until > now()),
    'reason',coalesce(d.ban_reason,''),'banned_until',d.banned_until);
end;
$$;

create or replace function public.admin_fetch_devices(p_pin text)
returns setof public.app_devices language plpgsql security definer set search_path = public
as $$
begin
  if not public.admin_pin_valid(p_pin) then raise exception 'Неверный PIN'; end if;
  return query select * from public.app_devices order by last_seen desc;
end;
$$;

create or replace function public.admin_set_chat_role(
  p_pin text, p_device_id uuid, p_role text
) returns jsonb language plpgsql security definer set search_path = public, pg_temp
as $$
declare d public.app_devices;
begin
  if not public.admin_pin_valid(p_pin) then raise exception 'Неверный PIN'; end if;
  if p_role not in ('none','vip','moderator','admin') then raise exception 'Неизвестная роль'; end if;
  update public.app_devices
    set chat_role=p_role,
        is_chat_admin=(p_role in ('moderator','admin'))
    where device_id=p_device_id
    returning * into d;
  if not found then raise exception 'Устройство не найдено'; end if;
  -- Update historical message badges too, so a newly assigned role appears immediately.
  update public.chat_messages
     set chat_role=d.chat_role, is_chat_admin=d.is_chat_admin
   where device_id=p_device_id;
  insert into public.admin_audit_log(action,device_id,details)
    values('CHAT_ROLE_SET',p_device_id,
      coalesce(d.profile_name,d.device_name)||' -> '||upper(p_role));
  return jsonb_build_object('device_id',d.device_id,'chat_role',d.chat_role,
    'is_chat_admin',d.is_chat_admin);
end;
$;

revoke all on function public.admin_set_chat_role(text,uuid,text) from public;
grant execute on function public.admin_set_chat_role(text,uuid,text) to anon, authenticated;

create or replace function public.admin_set_device_ban(
  p_pin text, p_device_id uuid, p_banned boolean,
  p_reason text default null, p_banned_until timestamptz default null
) returns jsonb language plpgsql security definer set search_path = public
as $$
declare d public.app_devices;
begin
  if not public.admin_pin_valid(p_pin) then raise exception 'Неверный PIN'; end if;
  update public.app_devices set
    is_banned=coalesce(p_banned,false),
    ban_reason=case when coalesce(p_banned,false) then left(coalesce(p_reason,'Нарушение правил'),300) else null end,
    banned_until=case when coalesce(p_banned,false) then p_banned_until else null end
  where device_id=p_device_id returning * into d;
  if not found then raise exception 'Устройство не найдено'; end if;
  insert into public.admin_audit_log(action,device_id,details)
  values (case when p_banned then 'BAN' else 'UNBAN' end,p_device_id,
          case when p_banned then coalesce(p_reason,'') else 'Разблокировано' end);
  return to_jsonb(d);
end;
$$;

create or replace function public.admin_fetch_audit(p_pin text)
returns setof public.admin_audit_log language plpgsql security definer set search_path = public
as $$
begin
  if not public.admin_pin_valid(p_pin) then raise exception 'Неверный PIN'; end if;
  return query select * from public.admin_audit_log order by created_at desc limit 100;
end;
$$;

create or replace function public.admin_dashboard_stats(p_pin text)
returns jsonb language plpgsql security definer set search_path = public
as $$
begin
  if not public.admin_pin_valid(p_pin) then raise exception 'Неверный PIN'; end if;
  return jsonb_build_object(
    'total_devices',(select count(*) from public.app_devices),
    'active_24h',(select count(*) from public.app_devices where last_seen >= now()-interval '24 hours'),
    'banned',(select count(*) from public.app_devices where is_banned and (banned_until is null or banned_until>now())),
    'last_seen',(select max(last_seen) from public.app_devices)
  );
end;
$$;

revoke all on function public.admin_validate_pin(text) from public;
revoke all on function public.device_ping(uuid,text,text,text,text) from public;
revoke all on function public.admin_fetch_devices(text) from public;
revoke all on function public.admin_set_device_ban(text,uuid,boolean,text,timestamptz) from public;
revoke all on function public.admin_fetch_audit(text) from public;
revoke all on function public.admin_dashboard_stats(text) from public;
grant execute on function public.admin_validate_pin(text) to anon, authenticated;
grant execute on function public.device_ping(uuid,text,text,text,text) to anon, authenticated;
grant execute on function public.admin_fetch_devices(text) to anon, authenticated;
grant execute on function public.admin_set_device_ban(text,uuid,boolean,text,timestamptz) to anon, authenticated;
grant execute on function public.admin_fetch_audit(text) to anon, authenticated;
grant execute on function public.admin_dashboard_stats(text) to anon, authenticated;
