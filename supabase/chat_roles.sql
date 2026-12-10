-- v1.1.2 chat roles migration (already applied to Supabase project).
alter table public.app_devices add column if not exists chat_role text not null default 'none';
alter table public.app_devices drop constraint if exists app_devices_chat_role_check;
alter table public.app_devices add constraint app_devices_chat_role_check check (chat_role in ('none','vip','moderator','admin'));
update public.app_devices set chat_role='admin' where is_chat_admin=true and chat_role='none';

alter table public.chat_messages add column if not exists chat_role text not null default 'none';
alter table public.chat_messages drop constraint if exists chat_messages_chat_role_check;
alter table public.chat_messages add constraint chat_messages_chat_role_check check (chat_role in ('none','vip','moderator','admin'));
update public.chat_messages set chat_role='admin' where is_chat_admin=true and chat_role='none';

create or replace function public.admin_set_chat_role(p_pin text,p_device_id uuid,p_role text)
returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare d public.app_devices;
begin
 if not public.admin_pin_valid(p_pin) then raise exception 'Неверный PIN'; end if;
 if p_role not in ('none','vip','moderator','admin') then raise exception 'Неизвестная роль'; end if;
 update public.app_devices set chat_role=p_role,is_chat_admin=(p_role in ('moderator','admin'))
 where device_id=p_device_id returning * into d;
 if not found then raise exception 'Устройство не найдено'; end if;
 insert into public.admin_audit_log(action,device_id,details)
 values('CHAT_ROLE_SET',p_device_id,coalesce(d.profile_name,d.device_name)||' -> '||upper(p_role));
 return jsonb_build_object('device_id',d.device_id,'chat_role',d.chat_role,'is_chat_admin',d.is_chat_admin);
end; $$;

create or replace function public.chat_send_message(p_device_id uuid,p_message text)
returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare d public.app_devices; body text; new_message public.chat_messages;
begin
 body:=btrim(coalesce(p_message,''));
 if char_length(body)<1 or char_length(body)>500 then raise exception 'Сообщение должно содержать от 1 до 500 символов'; end if;
 select * into d from public.app_devices where device_id=p_device_id;
 if not found or d.profile_name is null then raise exception 'Сначала создай профиль'; end if;
 if d.is_banned and (d.banned_until is null or d.banned_until>now()) then raise exception 'Доступ к чату заблокирован'; end if;
 if exists(select 1 from public.chat_messages where device_id=p_device_id and created_at>now()-interval '2 seconds') then raise exception 'Не отправляй сообщения так часто'; end if;
 if (select count(*) from public.chat_messages where device_id=p_device_id and created_at>now()-interval '1 minute')>=8 then raise exception 'Слишком много сообщений. Подожди немного'; end if;
 insert into public.chat_messages(device_id,message,profile_name,profile_name_color,is_chat_admin,chat_role)
 values(p_device_id,body,d.profile_name,d.profile_name_color,d.chat_role in ('moderator','admin'),d.chat_role)
 returning * into new_message;
 return jsonb_build_object('id',new_message.id,'device_id',new_message.device_id,'message',new_message.message,
 'created_at',new_message.created_at,'profile_name',new_message.profile_name,'profile_name_color',new_message.profile_name_color,
 'avatar_data',d.avatar_data,'is_chat_admin',new_message.is_chat_admin,'chat_role',new_message.chat_role);
end; $$;

drop function if exists public.chat_fetch_messages(uuid,bigint);
create function public.chat_fetch_messages(p_device_id uuid,p_after_id bigint default 0)
returns table(id bigint,device_id uuid,message text,created_at timestamptz,profile_name text,avatar_data text,
 is_chat_admin boolean,profile_name_color text,chat_role text)
language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if not exists(select 1 from public.app_devices where app_devices.device_id=p_device_id) then raise exception 'Устройство не зарегистрировано'; end if;
 return query select q.id,q.device_id,q.message,q.created_at,q.profile_name,q.avatar_data,q.is_chat_admin,q.profile_name_color,q.chat_role
 from (select cm.id,cm.device_id,cm.message,cm.created_at,coalesce(cm.profile_name,'Ученик') profile_name,d.avatar_data,
 cm.is_chat_admin,cm.profile_name_color,cm.chat_role from public.chat_messages cm
 left join public.app_devices d on d.device_id=cm.device_id
 where (coalesce(p_after_id,0)=0 or cm.id>p_after_id) order by cm.id desc
 limit case when coalesce(p_after_id,0)=0 then 50 else 100 end) q order by q.id asc;
end; $$;

drop function if exists public.chat_fetch_older_messages(uuid,bigint);
create function public.chat_fetch_older_messages(p_device_id uuid,p_before_id bigint)
returns table(id bigint,device_id uuid,message text,created_at timestamptz,profile_name text,avatar_data text,
 is_chat_admin boolean,profile_name_color text,chat_role text)
language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if not exists(select 1 from public.app_devices where app_devices.device_id=p_device_id) then raise exception 'Устройство не зарегистрировано'; end if;
 return query select q.id,q.device_id,q.message,q.created_at,q.profile_name,q.avatar_data,q.is_chat_admin,q.profile_name_color,q.chat_role
 from (select cm.id,cm.device_id,cm.message,cm.created_at,coalesce(cm.profile_name,'Ученик') profile_name,d.avatar_data,
 cm.is_chat_admin,cm.profile_name_color,cm.chat_role from public.chat_messages cm
 left join public.app_devices d on d.device_id=cm.device_id where cm.id<p_before_id order by cm.id desc limit 50) q
 order by q.id asc;
end; $$;

revoke all on function public.admin_set_chat_role(text,uuid,text) from public;
grant execute on function public.admin_set_chat_role(text,uuid,text) to anon,authenticated;
revoke all on function public.chat_send_message(uuid,text) from public;
grant execute on function public.chat_send_message(uuid,text) to anon,authenticated;
revoke all on function public.chat_fetch_messages(uuid,bigint) from public;
grant execute on function public.chat_fetch_messages(uuid,bigint) to anon,authenticated;
revoke all on function public.chat_fetch_older_messages(uuid,bigint) from public;
grant execute on function public.chat_fetch_older_messages(uuid,bigint) to anon,authenticated;
notify pgrst,'reload schema';