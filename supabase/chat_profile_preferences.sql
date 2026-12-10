-- v1.1.1: unique student names, editable name colors, durable chat snapshots.
-- Run against the project's Supabase database once.

alter table public.app_devices
  add column if not exists profile_name_color text not null default '#AEC6E5';
alter table public.app_devices
  drop constraint if exists app_devices_profile_name_color_format,
  add constraint app_devices_profile_name_color_format
    check (profile_name_color ~ '^#[0-9A-Fa-f]{6}$');

alter table public.chat_messages
  add column if not exists profile_name text,
  add column if not exists profile_name_color text not null default '#AEC6E5',
  add column if not exists is_chat_admin boolean not null default false;

update public.chat_messages cm
set profile_name = coalesce(d.profile_name, 'Ученик'),
    profile_name_color = coalesce(d.profile_name_color, '#AEC6E5'),
    is_chat_admin = coalesce(d.is_chat_admin, false)
from public.app_devices d
where d.device_id = cm.device_id and cm.profile_name is null;
update public.chat_messages set profile_name = 'Ученик' where profile_name is null;

create or replace function public.chat_set_profile(
  p_device_id uuid, p_name text, p_avatar_data text default null
) returns jsonb language plpgsql security definer set search_path=public,pg_temp
as $$
declare normalized_name text;
begin
  normalized_name:=btrim(regexp_replace(coalesce(p_name,''),'[[:space:]]+',' ','g'));
  if char_length(normalized_name)<2 or char_length(normalized_name)>24
     or normalized_name ~ '[[:cntrl:]]' then
    raise exception 'Имя должно содержать от 2 до 24 символов';
  end if;
  if p_avatar_data is not null and char_length(p_avatar_data)>20000 then
    raise exception 'Аватар слишком большой';
  end if;
  perform pg_advisory_xact_lock(hashtext(lower(normalized_name)));
  if exists(select 1 from public.app_devices d where lower(btrim(d.profile_name))=lower(normalized_name)
      and d.device_id<>p_device_id)
     and not exists(select 1 from public.app_devices d where d.device_id=p_device_id
      and lower(btrim(d.profile_name))=lower(normalized_name)) then
    raise exception 'Это имя уже занято. Выбери другое.';
  end if;
  update public.app_devices
     set profile_name=normalized_name, avatar_data=coalesce(p_avatar_data,avatar_data)
   where device_id=p_device_id
     and not (is_banned and (banned_until is null or banned_until>now()));
  if not found then raise exception 'Устройство не найдено или доступ заблокирован'; end if;
  return jsonb_build_object('profile_name',normalized_name,'profile_name_color',
    (select profile_name_color from public.app_devices where device_id=p_device_id),'saved',true);
end;
$$;

create or replace function public.chat_update_profile(
  p_device_id uuid, p_name text, p_name_color text
) returns jsonb language plpgsql security definer set search_path=public,pg_temp
as $$
declare normalized_name text;
begin
  normalized_name:=btrim(regexp_replace(coalesce(p_name,''),'[[:space:]]+',' ','g'));
  if char_length(normalized_name)<2 or char_length(normalized_name)>24
     or normalized_name ~ '[[:cntrl:]]' then
    raise exception 'Имя должно содержать от 2 до 24 символов';
  end if;
  if p_name_color !~ '^#[0-9A-Fa-f]{6}$' then raise exception 'Некорректный цвет имени'; end if;
  perform pg_advisory_xact_lock(hashtext(lower(normalized_name)));
  if exists(select 1 from public.app_devices d where lower(btrim(d.profile_name))=lower(normalized_name)
      and d.device_id<>p_device_id)
     and not exists(select 1 from public.app_devices d where d.device_id=p_device_id
      and lower(btrim(d.profile_name))=lower(normalized_name)) then
    raise exception 'Это имя уже занято. Выбери другое.';
  end if;
  update public.app_devices set profile_name=normalized_name, profile_name_color=upper(p_name_color)
   where device_id=p_device_id
     and not (is_banned and (banned_until is null or banned_until>now()));
  if not found then raise exception 'Устройство не найдено или доступ заблокирован'; end if;
  return jsonb_build_object('profile_name',normalized_name,'profile_name_color',upper(p_name_color),'saved',true);
end;
$$;

create or replace function public.chat_send_message(p_device_id uuid,p_message text)
returns jsonb language plpgsql security definer set search_path=public,pg_temp
as $$
declare d public.app_devices; body text; new_message public.chat_messages;
begin
  body:=btrim(coalesce(p_message,''));
  if char_length(body)<1 or char_length(body)>500 then raise exception 'Сообщение должно содержать от 1 до 500 символов'; end if;
  select * into d from public.app_devices where device_id=p_device_id;
  if not found or d.profile_name is null then raise exception 'Сначала создай профиль'; end if;
  if d.is_banned and (d.banned_until is null or d.banned_until>now()) then raise exception 'Доступ к чату заблокирован'; end if;
  if exists(select 1 from public.chat_messages where device_id=p_device_id and created_at>now()-interval '2 seconds') then
    raise exception 'Не отправляй сообщения так часто';
  end if;
  if (select count(*) from public.chat_messages where device_id=p_device_id and created_at>now()-interval '1 minute')>=8 then
    raise exception 'Слишком много сообщений. Подожди немного';
  end if;
  insert into public.chat_messages(device_id,message,profile_name,profile_name_color,is_chat_admin)
  values(p_device_id,body,d.profile_name,d.profile_name_color,d.is_chat_admin) returning * into new_message;
  return jsonb_build_object('id',new_message.id,'device_id',new_message.device_id,'message',new_message.message,
    'created_at',new_message.created_at,'profile_name',new_message.profile_name,
    'profile_name_color',new_message.profile_name_color,'avatar_data',d.avatar_data,
    'is_chat_admin',new_message.is_chat_admin);
end;
$$;

drop function if exists public.chat_fetch_messages(uuid,bigint);
create function public.chat_fetch_messages(p_device_id uuid,p_after_id bigint default 0)
returns table(id bigint,device_id uuid,message text,created_at timestamptz,
  profile_name text,avatar_data text,is_chat_admin boolean,profile_name_color text)
language plpgsql security definer set search_path=public,pg_temp
as $$
begin
  if not exists(select 1 from public.app_devices where app_devices.device_id=p_device_id) then raise exception 'Устройство не зарегистрировано'; end if;
  return query select q.id,q.device_id,q.message,q.created_at,q.profile_name,q.avatar_data,q.is_chat_admin,q.profile_name_color
  from (
    select cm.id,cm.device_id,cm.message,cm.created_at,coalesce(cm.profile_name,'Ученик') as profile_name,
      d.avatar_data,cm.is_chat_admin,cm.profile_name_color
    from public.chat_messages cm left join public.app_devices d on d.device_id=cm.device_id
    where (coalesce(p_after_id,0)=0 or cm.id>p_after_id)
    order by cm.id desc limit case when coalesce(p_after_id,0)=0 then 50 else 100 end
  ) q order by q.id asc;
end;
$$;

drop function if exists public.chat_fetch_older_messages(uuid,bigint);
create function public.chat_fetch_older_messages(p_device_id uuid,p_before_id bigint)
returns table(id bigint,device_id uuid,message text,created_at timestamptz,
  profile_name text,avatar_data text,is_chat_admin boolean,profile_name_color text)
language plpgsql security definer set search_path=public,pg_temp
as $$
begin
  if not exists(select 1 from public.app_devices where app_devices.device_id=p_device_id) then raise exception 'Устройство не зарегистрировано'; end if;
  return query select q.id,q.device_id,q.message,q.created_at,q.profile_name,q.avatar_data,q.is_chat_admin,q.profile_name_color
  from (
    select cm.id,cm.device_id,cm.message,cm.created_at,coalesce(cm.profile_name,'Ученик') as profile_name,
      d.avatar_data,cm.is_chat_admin,cm.profile_name_color
    from public.chat_messages cm left join public.app_devices d on d.device_id=cm.device_id
    where cm.id<p_before_id order by cm.id desc limit 50
  ) q order by q.id asc;
end;
$$;

revoke all on function public.chat_set_profile(uuid,text,text) from public;
revoke all on function public.chat_update_profile(uuid,text,text) from public;
revoke all on function public.chat_send_message(uuid,text) from public;
revoke all on function public.chat_fetch_messages(uuid,bigint) from public;
revoke all on function public.chat_fetch_older_messages(uuid,bigint) from public;
grant execute on function public.chat_set_profile(uuid,text,text) to anon,authenticated;
grant execute on function public.chat_update_profile(uuid,text,text) to anon,authenticated;
grant execute on function public.chat_send_message(uuid,text) to anon,authenticated;
grant execute on function public.chat_fetch_messages(uuid,bigint) to anon,authenticated;
grant execute on function public.chat_fetch_older_messages(uuid,bigint) to anon,authenticated;
notify pgrst,'reload schema';