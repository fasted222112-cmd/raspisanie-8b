-- Feature pack v1.0 for Расписание 8Б. Applied to Supabase project ggmwrekogdyxryfmugkw.
alter table public.app_devices add column if not exists profile_frame text not null default 'none', add column if not exists profile_status text not null default '', add column if not exists achievement_points integer not null default 0;
alter table public.app_devices drop constraint if exists app_devices_profile_frame_check;
alter table public.app_devices add constraint app_devices_profile_frame_check check(profile_frame in ('none','silver','gold','neon'));
alter table public.app_devices drop constraint if exists app_devices_profile_status_length;
alter table public.app_devices add constraint app_devices_profile_status_length check(char_length(profile_status)<=48);

alter table public.chat_messages add column if not exists edited_at timestamptz, add column if not exists deleted_at timestamptz, add column if not exists reply_to_id bigint, add column if not exists is_pinned boolean not null default false;
do $$ begin if not exists(select 1 from pg_constraint where conname='chat_messages_reply_to_id_fkey') then alter table public.chat_messages add constraint chat_messages_reply_to_id_fkey foreign key(reply_to_id) references public.chat_messages(id) on delete set null; end if; end $$;
create index if not exists chat_messages_reply_idx on public.chat_messages(reply_to_id);
create index if not exists chat_messages_pinned_idx on public.chat_messages(is_pinned) where is_pinned;

create table if not exists public.chat_reactions(id bigint generated always as identity primary key,message_id bigint not null references public.chat_messages(id) on delete cascade,device_id uuid not null references public.app_devices(device_id) on delete cascade,reaction text not null check(reaction in ('👍','❤️','😂','🔥','👏','😮')),created_at timestamptz not null default now(),unique(message_id,device_id,reaction));
alter table public.chat_reactions enable row level security; revoke all on public.chat_reactions from anon,authenticated,public;
create table if not exists public.app_notification_reads(device_id uuid not null references public.app_devices(device_id) on delete cascade,notification_id bigint not null references public.app_notifications(id) on delete cascade,read_at timestamptz not null default now(),primary key(device_id,notification_id));
alter table public.app_notification_reads enable row level security; revoke all on public.app_notification_reads from anon,authenticated,public;
alter table public.app_notifications add column if not exists category text not null default 'announcement';
alter table public.app_notifications drop constraint if exists app_notifications_category_check;
alter table public.app_notifications add constraint app_notifications_category_check check(category in ('announcement','schedule','system'));
alter table public.schedule_lessons add column if not exists is_cancelled boolean not null default false, add column if not exists replacement_subject text, add column if not exists schedule_note text;

create table if not exists public.app_achievements(code text primary key,title text not null,description text not null,icon text not null,points integer not null default 0);
insert into public.app_achievements(code,title,description,icon,points) values
('first_message','Первое слово','Отправь первое сообщение в чат','💬',5),('chat_10','На связи','Отправь 10 сообщений','⚡',10),('chat_50','Активист','Отправь 50 сообщений','🏆',25),('profile_custom','Мой стиль','Настрой статус или рамку профиля','🎨',10),('chat_reactor','Реакция','Поставь первую реакцию','❤️',5)
on conflict(code) do update set title=excluded.title,description=excluded.description,icon=excluded.icon,points=excluded.points;

create or replace function public.chat_send_message_v2(p_device_id uuid,p_message text,p_reply_to_id bigint default null) returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare d public.app_devices; body text; mid bigint;
begin
 body:=btrim(coalesce(p_message,'')); if char_length(body)<1 or char_length(body)>500 then raise exception 'Сообщение должно содержать от 1 до 500 символов'; end if;
 select * into d from public.app_devices where device_id=p_device_id;
 if not found or d.profile_name is null then raise exception 'Сначала создай профиль'; end if;
 if d.is_banned and (d.banned_until is null or d.banned_until>now()) then raise exception 'Доступ к чату заблокирован'; end if;
 if exists(select 1 from public.chat_messages where device_id=p_device_id and created_at>now()-interval '2 seconds') then raise exception 'Не отправляй сообщения так часто'; end if;
 if (select count(*) from public.chat_messages where device_id=p_device_id and created_at>now()-interval '1 minute')>=8 then raise exception 'Слишком много сообщений. Подожди немного'; end if;
 if p_reply_to_id is not null and not exists(select 1 from public.chat_messages where id=p_reply_to_id and deleted_at is null) then raise exception 'Сообщение для ответа не найдено'; end if;
 insert into public.chat_messages(device_id,message,profile_name,profile_name_color,is_chat_admin,chat_role,reply_to_id) values(p_device_id,body,d.profile_name,d.profile_name_color,d.chat_role in ('moderator','admin'),d.chat_role,p_reply_to_id) returning id into mid;
 return jsonb_build_object('id',mid,'sent',true);
end $$;

drop function if exists public.chat_fetch_messages_v2(uuid,bigint);
create function public.chat_fetch_messages_v2(p_device_id uuid,p_after_id bigint default 0)
returns table(id bigint,device_id uuid,message text,created_at timestamptz,profile_name text,avatar_data text,is_chat_admin boolean,profile_name_color text,chat_role text,edited_at timestamptz,deleted_at timestamptz,reply_to_id bigint,reply_preview text,is_pinned boolean,reactions jsonb,profile_frame text,profile_status text)
language plpgsql security definer set search_path=public,pg_temp as $$
begin
 if not exists(select 1 from public.app_devices ad where ad.device_id=p_device_id) then raise exception 'Устройство не зарегистрировано'; end if;
 return query select cm.id,cm.device_id,case when cm.deleted_at is not null then 'Сообщение удалено' else cm.message end,cm.created_at,coalesce(cm.profile_name,'Ученик'),d.avatar_data,cm.is_chat_admin,cm.profile_name_color,cm.chat_role,cm.edited_at,cm.deleted_at,cm.reply_to_id,case when rp.id is null then null else left(rp.message,100) end,cm.is_pinned,
 coalesce((select jsonb_agg(jsonb_build_object('reaction',x.reaction,'count',x.cnt,'mine',x.mine)) from (select cr.reaction,count(*)::int cnt,bool_or(cr.device_id=p_device_id) mine from public.chat_reactions cr where cr.message_id=cm.id group by cr.reaction) x),'[]'::jsonb),d.profile_frame,d.profile_status
 from public.chat_messages cm left join public.app_devices d on d.device_id=cm.device_id left join public.chat_messages rp on rp.id=cm.reply_to_id where(coalesce(p_after_id,0)=0 or cm.id>p_after_id) order by cm.id desc limit case when coalesce(p_after_id,0)=0 then 50 else 100 end;
end $$;

create or replace function public.chat_edit_message(p_device_id uuid,p_message_id bigint,p_message text) returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare body text; begin body:=btrim(coalesce(p_message,'')); if char_length(body)<1 or char_length(body)>500 then raise exception 'Сообщение должно содержать от 1 до 500 символов'; end if;
 update public.chat_messages set message=body,edited_at=now() where id=p_message_id and device_id=p_device_id and deleted_at is null and created_at>now()-interval '15 minutes';
 if not found then raise exception 'Можно изменить только своё сообщение в течение 15 минут'; end if; return jsonb_build_object('saved',true); end $$;
create or replace function public.chat_delete_message(p_device_id uuid,p_message_id bigint) returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
begin update public.chat_messages set message='Сообщение удалено',deleted_at=now(),edited_at=null where id=p_message_id and device_id=p_device_id and deleted_at is null and created_at>now()-interval '15 minutes';
 if not found then raise exception 'Можно удалить только своё сообщение в течение 15 минут'; end if; return jsonb_build_object('deleted',true); end $$;
create or replace function public.chat_toggle_reaction(p_device_id uuid,p_message_id bigint,p_reaction text) returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
begin if p_reaction not in ('👍','❤️','😂','🔥','👏','😮') then raise exception 'Неизвестная реакция'; end if;
 if not exists(select 1 from public.app_devices ad where ad.device_id=p_device_id) then raise exception 'Устройство не зарегистрировано'; end if;
 if not exists(select 1 from public.chat_messages where id=p_message_id and deleted_at is null) then raise exception 'Сообщение недоступно'; end if;
 if exists(select 1 from public.chat_reactions where message_id=p_message_id and device_id=p_device_id and reaction=p_reaction) then delete from public.chat_reactions where message_id=p_message_id and device_id=p_device_id and reaction=p_reaction; return jsonb_build_object('active',false); end if;
 insert into public.chat_reactions(message_id,device_id,reaction) values(p_message_id,p_device_id,p_reaction) on conflict do nothing; return jsonb_build_object('active',true); end $$;
create or replace function public.admin_pin_chat_message(p_pin text,p_message_id bigint,p_pinned boolean) returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
begin if not public.admin_pin_valid(p_pin) then raise exception 'Неверный PIN'; end if; update public.chat_messages set is_pinned=coalesce(p_pinned,false) where id=p_message_id and deleted_at is null;
 if not found then raise exception 'Сообщение не найдено'; end if; insert into public.admin_audit_log(action,details) values(case when p_pinned then 'CHAT_PIN' else 'CHAT_UNPIN' end,'Сообщение #'||p_message_id); return jsonb_build_object('pinned',p_pinned); end $$;

create or replace function public.chat_update_profile_style(p_device_id uuid,p_frame text,p_status text) returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
begin if p_frame not in ('none','silver','gold','neon') then raise exception 'Неизвестная рамка'; end if; if char_length(coalesce(p_status,''))>48 then raise exception 'Статус слишком длинный'; end if;
 update public.app_devices set profile_frame=p_frame,profile_status=btrim(coalesce(p_status,'')) where device_id=p_device_id and not(is_banned and(banned_until is null or banned_until>now()));
 if not found then raise exception 'Устройство не найдено или доступ заблокирован'; end if; return jsonb_build_object('profile_frame',p_frame,'profile_status',btrim(coalesce(p_status,''))); end $$;
create or replace function public.device_get_profile(p_device_id uuid) returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare d public.app_devices; begin select * into d from public.app_devices where device_id=p_device_id; if not found then return jsonb_build_object('exists',false); end if;
 return jsonb_build_object('exists',true,'profile_name',d.profile_name,'profile_name_color',d.profile_name_color,'avatar_data',d.avatar_data,'profile_frame',d.profile_frame,'profile_status',d.profile_status,'chat_role',d.chat_role); end $$;

create or replace function public.device_fetch_notifications_v2(p_device_id uuid) returns table(id bigint,title text,message text,category text,created_at timestamptz,is_read boolean) language plpgsql security definer set search_path=public,pg_temp as $$
begin if not exists(select 1 from public.app_devices ad where ad.device_id=p_device_id) then raise exception 'Устройство не зарегистрировано'; end if;
 return query select n.id,n.title,n.message,n.category,n.created_at,(r.notification_id is not null) from public.app_notifications n left join public.app_notification_reads r on r.notification_id=n.id and r.device_id=p_device_id where n.created_at>=now()-interval '30 days' order by n.id desc limit 100; end $$;
create or replace function public.device_mark_notification_read(p_device_id uuid,p_notification_id bigint) returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
begin if not exists(select 1 from public.app_devices ad where ad.device_id=p_device_id) then raise exception 'Устройство не зарегистрировано'; end if;
 insert into public.app_notification_reads(device_id,notification_id) values(p_device_id,p_notification_id) on conflict do nothing; return jsonb_build_object('read',true); end $$;
create or replace function public.device_mark_all_notifications_read(p_device_id uuid) returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare n integer; begin if not exists(select 1 from public.app_devices ad where ad.device_id=p_device_id) then raise exception 'Устройство не зарегистрировано'; end if;
 insert into public.app_notification_reads(device_id,notification_id) select p_device_id,id from public.app_notifications on conflict do nothing; get diagnostics n=row_count; return jsonb_build_object('marked',n); end $$;

create or replace function public.device_get_achievements(p_device_id uuid) returns table(code text,title text,description text,icon text,points integer,earned boolean,progress integer,target integer) language plpgsql security definer set search_path=public,pg_temp as $$
declare msg_count integer; reaction_count integer; styled boolean; begin if not exists(select 1 from public.app_devices ad where ad.device_id=p_device_id) then raise exception 'Устройство не зарегистрировано'; end if;
 select count(*) into msg_count from public.chat_messages where device_id=p_device_id and deleted_at is null; select count(*) into reaction_count from public.chat_reactions where device_id=p_device_id; select(profile_frame<>'none' or profile_status<>'') into styled from public.app_devices where device_id=p_device_id;
 return query select a.code,a.title,a.description,a.icon,a.points,case a.code when 'first_message' then msg_count>=1 when 'chat_10' then msg_count>=10 when 'chat_50' then msg_count>=50 when 'profile_custom' then coalesce(styled,false) when 'chat_reactor' then reaction_count>=1 else false end,
 case a.code when 'first_message' then least(msg_count,1) when 'chat_10' then least(msg_count,10) when 'chat_50' then least(msg_count,50) when 'profile_custom' then case when coalesce(styled,false) then 1 else 0 end when 'chat_reactor' then least(reaction_count,1) else 0 end,
 case a.code when 'first_message' then 1 when 'chat_10' then 10 when 'chat_50' then 50 else 1 end from public.app_achievements a order by a.points,a.code; end $$;

create or replace function public.admin_device_analytics(p_pin text) returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
begin if not public.admin_pin_valid(p_pin) then raise exception 'Неверный PIN'; end if; return jsonb_build_object('total',(select count(*) from public.app_devices),'active_24h',(select count(*) from public.app_devices where last_seen>=now()-interval '24 hours'),'active_7d',(select count(*) from public.app_devices where last_seen>=now()-interval '7 days'),'inactive_30d',(select count(*) from public.app_devices where last_seen<now()-interval '30 days'),'ios',(select count(*) from public.app_devices where manufacturer='Web' and(device_name ilike '%iphone%' or model ilike '%iphone%' or model ilike '%ipad%')),'android',(select count(*) from public.app_devices where manufacturer<>'Web'),'models',(select coalesce(jsonb_agg(jsonb_build_object('model',model,'devices',cnt) order by cnt desc),'[]'::jsonb) from(select coalesce(nullif(model,''),'Неизвестно') model,count(*) cnt from public.app_devices group by 1 order by 2 desc limit 12) q)); end $$;
create or replace function public.admin_update_lesson_status(p_pin text,p_lesson_id uuid,p_is_cancelled boolean,p_replacement_subject text default null,p_note text default null) returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare l public.schedule_lessons; day_label text; notice text; begin
 if not public.admin_pin_valid(p_pin) then raise exception 'Неверный PIN'; end if;
 update public.schedule_lessons set is_cancelled=coalesce(p_is_cancelled,false),replacement_subject=nullif(btrim(coalesce(p_replacement_subject,'')),''),schedule_note=left(btrim(coalesce(p_note,'')),160),updated_at=now() where id=p_lesson_id returning * into l;
 if not found then raise exception 'Урок не найден'; end if;
 day_label:=case l.weekday when 1 then 'Понедельник' when 2 then 'Вторник' when 3 then 'Среда' when 4 then 'Четверг' when 5 then 'Пятница' when 6 then 'Суббота' else 'Воскресенье' end;
 notice:=day_label||', урок '||l.lesson_number||': '||case when l.is_cancelled then 'отменён' when l.replacement_subject is not null then 'замена — '||l.replacement_subject else 'изменено расписание — '||l.subject end;
 if l.schedule_note is not null and l.schedule_note<>'' then notice:=notice||'. '||l.schedule_note; end if;
 insert into public.app_notifications(title,message,category) values('Изменение расписания',notice,'schedule');
 insert into public.admin_audit_log(action,details) values('SCHEDULE_CHANGE',notice);
 return jsonb_build_object('id',l.id,'is_cancelled',l.is_cancelled,'replacement_subject',l.replacement_subject,'schedule_note',l.schedule_note);
end $$;

create or replace function public.admin_send_notification_v2(p_pin text,p_title text,p_message text,p_category text default 'announcement') returns jsonb language plpgsql security definer set search_path=public,pg_temp as $$
declare n public.app_notifications; recipients integer; begin if not public.admin_pin_valid(p_pin) then raise exception 'Неверный PIN'; end if; if p_category not in('announcement','schedule','system') then raise exception 'Неизвестная категория'; end if;
 if char_length(trim(coalesce(p_title,''))) not between 1 and 100 then raise exception 'Заголовок должен содержать от 1 до 100 символов'; end if; if char_length(trim(coalesce(p_message,''))) not between 1 and 1000 then raise exception 'Текст должен содержать от 1 до 1000 символов'; end if;
 insert into public.app_notifications(title,message,category) values(trim(p_title),trim(p_message),p_category) returning * into n; select count(*) into recipients from public.app_devices where last_seen>=now()-interval '180 days';
 insert into public.admin_audit_log(action,details) values('BROADCAST','Уведомление #'||n.id||' ['||p_category||']: '||left(n.title,100)); return jsonb_build_object('id',n.id,'recipients',recipients,'created_at',n.created_at); end $$;

revoke all on function public.chat_send_message_v2(uuid,text,bigint) from public;
revoke all on function public.chat_fetch_messages_v2(uuid,bigint) from public;
revoke all on function public.chat_edit_message(uuid,bigint,text) from public;
revoke all on function public.chat_delete_message(uuid,bigint) from public;
revoke all on function public.chat_toggle_reaction(uuid,bigint,text) from public;
revoke all on function public.admin_pin_chat_message(text,bigint,boolean) from public;
revoke all on function public.chat_update_profile_style(uuid,text,text) from public;
revoke all on function public.device_get_profile(uuid) from public;
revoke all on function public.device_fetch_notifications_v2(uuid) from public;
revoke all on function public.device_mark_notification_read(uuid,bigint) from public;
revoke all on function public.device_mark_all_notifications_read(uuid) from public;
revoke all on function public.device_get_achievements(uuid) from public;
revoke all on function public.admin_device_analytics(text) from public;
revoke all on function public.admin_update_lesson_status(text,uuid,boolean,text,text) from public;
revoke all on function public.admin_send_notification_v2(text,text,text,text) from public;
grant execute on function public.chat_send_message_v2(uuid,text,bigint),public.chat_fetch_messages_v2(uuid,bigint),public.chat_edit_message(uuid,bigint,text),public.chat_delete_message(uuid,bigint),public.chat_toggle_reaction(uuid,bigint,text),public.chat_update_profile_style(uuid,text,text),public.device_get_profile(uuid),public.device_fetch_notifications_v2(uuid),public.device_mark_notification_read(uuid,bigint),public.device_mark_all_notifications_read(uuid),public.device_get_achievements(uuid) to anon,authenticated;
grant execute on function public.admin_pin_chat_message(text,bigint,boolean),public.admin_device_analytics(text),public.admin_update_lesson_status(text,uuid,boolean,text,text),public.admin_send_notification_v2(text,text,text,text) to anon,authenticated;
notify pgrst,'reload schema';
