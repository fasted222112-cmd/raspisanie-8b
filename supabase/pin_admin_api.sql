-- PIN-only admin API. Run this file in Supabase SQL Editor.
create schema if not exists extensions;
create extension if not exists pgcrypto with schema extensions;

create table if not exists public.admin_pin_config (
  singleton boolean primary key default true check (singleton),
  pin_hashes text[] not null
);
alter table public.admin_pin_config enable row level security;
revoke all on public.admin_pin_config from anon, authenticated, public;

create or replace function public.admin_pin_valid(p_pin text)
returns boolean
language sql
security definer
set search_path = public, extensions
as $$
  select exists (
    select 1
    from public.admin_pin_config c
    cross join lateral unnest(c.pin_hashes) as h(hash)
    where c.singleton = true
      and p_pin is not null
      and h.hash = extensions.crypt(p_pin, h.hash)
  );
$$;
revoke all on function public.admin_pin_valid(text) from public, anon, authenticated;

create or replace function public.admin_fetch_schedule(p_pin text)
returns setof public.schedule_lessons
language plpgsql
security definer
set search_path = public
as $$
begin
  if not public.admin_pin_valid(p_pin) then
    raise exception 'Неверный PIN';
  end if;
  return query
    select * from public.schedule_lessons
    order by weekday asc, lesson_number asc;
end;
$$;

create or replace function public.admin_fetch_history(p_pin text)
returns setof public.schedule_change_log
language plpgsql
security definer
set search_path = public
as $$
begin
  if not public.admin_pin_valid(p_pin) then
    raise exception 'Неверный PIN';
  end if;
  return query
    select * from public.schedule_change_log
    order by changed_at desc
    limit 50;
end;
$$;

create or replace function public.admin_update_lesson(
  p_pin text,
  p_weekday smallint,
  p_lesson_number smallint,
  p_subject text,
  p_starts_at time,
  p_ends_at time
)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  saved public.schedule_lessons;
begin
  if not public.admin_pin_valid(p_pin) then
    raise exception 'Неверный PIN';
  end if;
  if p_weekday not between 1 and 5
     or p_lesson_number not between 1 and 10
     or nullif(trim(p_subject), '') is null
     or p_ends_at <= p_starts_at then
    raise exception 'Некорректные данные урока';
  end if;

  insert into public.schedule_lessons
    (weekday, lesson_number, subject, starts_at, ends_at)
  values
    (p_weekday, p_lesson_number, trim(p_subject), p_starts_at, p_ends_at)
  on conflict (weekday, lesson_number) do update
    set subject = excluded.subject,
        starts_at = excluded.starts_at,
        ends_at = excluded.ends_at
  returning * into saved;

  return to_jsonb(saved);
end;
$$;

revoke all on function public.admin_fetch_schedule(text) from public;
revoke all on function public.admin_fetch_history(text) from public;
revoke all on function public.admin_update_lesson(text, smallint, smallint, text, time, time) from public;
grant execute on function public.admin_fetch_schedule(text) to anon, authenticated;
grant execute on function public.admin_fetch_history(text) to anon, authenticated;
grant execute on function public.admin_update_lesson(text, smallint, smallint, text, time, time) to anon, authenticated;
