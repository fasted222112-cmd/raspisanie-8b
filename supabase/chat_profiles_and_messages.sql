-- Student profiles and the class group chat for Расписание 8Б.
-- This migration has already been applied to the connected Supabase project.

alter table public.app_devices
  add column if not exists profile_name text,
  add column if not exists avatar_data text;

alter table public.app_devices
  drop constraint if exists app_devices_profile_name_length,
  add constraint app_devices_profile_name_length
    check (profile_name is null or char_length(profile_name) between 2 and 24),
  drop constraint if exists app_devices_avatar_data_length,
  add constraint app_devices_avatar_data_length
    check (avatar_data is null or char_length(avatar_data) <= 20000);

create table if not exists public.chat_messages (
  id bigint generated always as identity primary key,
  device_id uuid not null references public.app_devices(device_id) on delete cascade,
  message text not null check (char_length(message) between 1 and 500),
  created_at timestamptz not null default now()
);
create index if not exists chat_messages_id_idx on public.chat_messages(id desc);
create index if not exists chat_messages_device_created_idx on public.chat_messages(device_id, created_at desc);
alter table public.chat_messages enable row level security;
revoke all on public.chat_messages from anon, authenticated, public;

create or replace function public.chat_set_profile(
  p_device_id uuid,
  p_name text,
  p_avatar_data text default null
) returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare normalized_name text;
begin
  normalized_name := btrim(coalesce(p_name, ''));
  if char_length(normalized_name) < 2 or char_length(normalized_name) > 24
     or normalized_name ~ '[[:cntrl:]]' then
    raise exception 'Имя должно содержать от 2 до 24 символов';
  end if;
  if p_avatar_data is not null and char_length(p_avatar_data) > 20000 then
    raise exception 'Аватар слишком большой';
  end if;

  update public.app_devices
     set profile_name = normalized_name,
         avatar_data = p_avatar_data
   where device_id = p_device_id
     and not (is_banned and (banned_until is null or banned_until > now()));

  if not found then
    raise exception 'Устройство не найдено или доступ заблокирован';
  end if;
  return jsonb_build_object('profile_name', normalized_name, 'saved', true);
end;
$$;

create or replace function public.chat_send_message(
  p_device_id uuid,
  p_message text
) returns jsonb
language plpgsql
security definer
set search_path = public, pg_temp
as $$
declare d public.app_devices;
declare body text;
declare new_message public.chat_messages;
begin
  body := btrim(coalesce(p_message, ''));
  if char_length(body) < 1 or char_length(body) > 500 then
    raise exception 'Сообщение должно содержать от 1 до 500 символов';
  end if;

  select * into d from public.app_devices where device_id = p_device_id;
  if not found or d.profile_name is null then
    raise exception 'Сначала создай профиль';
  end if;
  if d.is_banned and (d.banned_until is null or d.banned_until > now()) then
    raise exception 'Доступ к чату заблокирован';
  end if;

  if exists (
    select 1 from public.chat_messages
     where device_id = p_device_id and created_at > now() - interval '2 seconds'
  ) then
    raise exception 'Не отправляй сообщения так часто';
  end if;
  if (select count(*) from public.chat_messages
       where device_id = p_device_id and created_at > now() - interval '1 minute') >= 8 then
    raise exception 'Слишком много сообщений. Подожди немного';
  end if;

  insert into public.chat_messages(device_id, message)
  values (p_device_id, body)
  returning * into new_message;

  return jsonb_build_object(
    'id', new_message.id,
    'device_id', new_message.device_id,
    'message', new_message.message,
    'created_at', new_message.created_at,
    'profile_name', d.profile_name,
    'avatar_data', d.avatar_data
  );
end;
$$;

create or replace function public.chat_fetch_messages(
  p_device_id uuid,
  p_after_id bigint default 0
) returns table (
  id bigint,
  device_id uuid,
  message text,
  created_at timestamptz,
  profile_name text,
  avatar_data text
)
language plpgsql
security definer
set search_path = public, pg_temp
as $$
begin
  if not exists (select 1 from public.app_devices where app_devices.device_id = p_device_id) then
    raise exception 'Устройство не зарегистрировано';
  end if;

  return query
    select q.id, q.device_id, q.message, q.created_at, q.profile_name, q.avatar_data
    from (
      select cm.id, cm.device_id, cm.message, cm.created_at,
             coalesce(d.profile_name, 'Ученик') as profile_name,
             d.avatar_data
        from public.chat_messages cm
        join public.app_devices d on d.device_id = cm.device_id
       where (coalesce(p_after_id, 0) = 0 or cm.id > p_after_id)
       order by cm.id desc
       limit case when coalesce(p_after_id, 0) = 0 then 50 else 100 end
    ) q
    order by q.id asc;
end;
$$;

revoke all on function public.chat_set_profile(uuid,text,text) from public;
revoke all on function public.chat_send_message(uuid,text) from public;
revoke all on function public.chat_fetch_messages(uuid,bigint) from public;
grant execute on function public.chat_set_profile(uuid,text,text) to anon, authenticated;
grant execute on function public.chat_send_message(uuid,text) to anon, authenticated;
grant execute on function public.chat_fetch_messages(uuid,bigint) to anon, authenticated;
