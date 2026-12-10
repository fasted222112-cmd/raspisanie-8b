-- Server-side avatar upload restriction for Tamerlan's known device.
alter table public.app_devices add column if not exists avatar_upload_blocked boolean not null default false;
update public.app_devices set avatar_upload_blocked=true,avatar_data=null
where device_id='35b6ff5e-c9cd-4bda-b5d6-ae872727834a'::uuid
   or lower(btrim(coalesce(profile_name,''))) in ('тамерлан','таймерван');
create or replace function public.chat_set_profile(p_device_id uuid,p_name text,p_avatar_data text default null)
returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare normalized_name text; declare d public.app_devices;
begin
 normalized_name:=btrim(coalesce(p_name,''));
 if char_length(normalized_name)<2 or char_length(normalized_name)>24 or normalized_name~'[[:cntrl:]]' then raise exception 'Имя должно содержать от 2 до 24 символов'; end if;
 if p_avatar_data is not null and char_length(p_avatar_data)>20000 then raise exception 'Аватар слишком большой'; end if;
 select * into d from public.app_devices where device_id=p_device_id;
 if not found or (d.is_banned and (d.banned_until is null or d.banned_until>now())) then raise exception 'Устройство не найдено или доступ заблокирован'; end if;
 if coalesce(d.avatar_upload_blocked,false) and p_avatar_data is not null then raise exception 'Для этого пользователя загрузка аватарки отключена'; end if;
 if lower(btrim(normalized_name)) in ('тамерлан','таймерван') and p_avatar_data is not null then raise exception 'Для этого пользователя загрузка аватарки отключена'; end if;
 update public.app_devices set profile_name=normalized_name,avatar_data=case when coalesce(d.avatar_upload_blocked,false) then null else p_avatar_data end where device_id=p_device_id;
 return jsonb_build_object('profile_name',normalized_name,'saved',true,'avatar_upload_blocked',coalesce(d.avatar_upload_blocked,false));
end; $$;
revoke all on function public.chat_set_profile(uuid,text,text) from public;
grant execute on function public.chat_set_profile(uuid,text,text) to anon,authenticated;

create or replace function public.device_get_profile(p_device_id uuid)
returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare d public.app_devices;
begin
 select * into d from public.app_devices where device_id=p_device_id;
 if not found then return jsonb_build_object('exists',false); end if;
 return jsonb_build_object('exists',true,'profile_name',d.profile_name,'profile_name_color',d.profile_name_color,
 'avatar_data',d.avatar_data,'profile_frame',d.profile_frame,'profile_status',d.profile_status,
 'profile_name_gradient',d.profile_name_gradient,'chat_role',d.chat_role,
 'avatar_upload_blocked',coalesce(d.avatar_upload_blocked,false));
end; $$;
