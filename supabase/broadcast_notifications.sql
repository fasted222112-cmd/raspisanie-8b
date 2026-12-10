-- Shared announcement inbox for Android/iOS clients.
-- Run once in Supabase SQL Editor after device_admin_api.sql.

create table if not exists public.app_notifications (
  id bigint generated always as identity primary key,
  title text not null check (char_length(title) between 1 and 100),
  message text not null check (char_length(message) between 1 and 1000),
  created_at timestamptz not null default now()
);
create index if not exists app_notifications_created_idx on public.app_notifications(id desc);
alter table public.app_notifications enable row level security;
revoke all on public.app_notifications from anon, authenticated, public;

create or replace function public.admin_send_notification(p_pin text,p_title text,p_message text)
returns jsonb language plpgsql security definer set search_path=public
as $$
declare n public.app_notifications;
declare recipients integer;
begin
  if not public.admin_pin_valid(p_pin) then raise exception 'Неверный PIN'; end if;
  if p_title is null or char_length(trim(p_title)) not between 1 and 100 then
    raise exception 'Заголовок должен содержать от 1 до 100 символов';
  end if;
  if p_message is null or char_length(trim(p_message)) not between 1 and 1000 then
    raise exception 'Текст должен содержать от 1 до 1000 символов';
  end if;
  insert into public.app_notifications(title,message)
  values(trim(p_title),trim(p_message)) returning * into n;
  select count(*) into recipients from public.app_devices
    where last_seen >= now()-interval '180 days';
  insert into public.admin_audit_log(action,details)
  values('BROADCAST','Уведомление #'||n.id||': '||left(n.title,100));
  return jsonb_build_object('id',n.id,'recipients',recipients,'created_at',n.created_at);
end;
$$;

create or replace function public.device_fetch_notifications(p_device_id uuid,p_after_id bigint default 0)
returns setof public.app_notifications
language plpgsql security definer set search_path=public
as $$
begin
  if p_device_id is null or not exists(select 1 from public.app_devices where device_id=p_device_id) then
    raise exception 'Устройство не зарегистрировано';
  end if;
  return query
    select * from public.app_notifications
    where id>greatest(coalesce(p_after_id,0),0)
      and created_at>=now()-interval '30 days'
    order by id asc limit 20;
end;
$$;

revoke all on function public.admin_send_notification(text,text,text) from public;
revoke all on function public.device_fetch_notifications(uuid,bigint) from public;
grant execute on function public.admin_send_notification(text,text,text) to anon,authenticated;
grant execute on function public.device_fetch_notifications(uuid,bigint) to anon,authenticated;
