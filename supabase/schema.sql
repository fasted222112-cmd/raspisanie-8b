-- Расписание 8Б: Supabase schema
-- Run once in Supabase Dashboard -> SQL Editor.

create table if not exists public.schedule_lessons (
  id uuid primary key default gen_random_uuid(),
  weekday smallint not null check (weekday between 1 and 5),
  lesson_number smallint not null check (lesson_number between 1 and 10),
  subject text not null,
  starts_at time not null,
  ends_at time not null,
  updated_at timestamptz not null default now(),
  updated_by uuid references auth.users(id) on delete set null,
  unique (weekday, lesson_number),
  check (ends_at > starts_at)
);

create table if not exists public.admin_users (
  user_id uuid primary key references auth.users(id) on delete cascade,
  created_at timestamptz not null default now()
);

create table if not exists public.schedule_change_log (
  id bigint generated always as identity primary key,
  changed_at timestamptz not null default now(),
  changed_by uuid references auth.users(id) on delete set null,
  weekday smallint not null,
  lesson_number smallint not null,
  action text not null check (action in ('INSERT', 'UPDATE', 'DELETE')),
  old_subject text,
  new_subject text,
  old_starts_at time,
  new_starts_at time,
  old_ends_at time,
  new_ends_at time
);

create index if not exists schedule_change_log_changed_at_idx
  on public.schedule_change_log (changed_at desc);

alter table public.schedule_lessons enable row level security;
alter table public.admin_users enable row level security;
alter table public.schedule_change_log enable row level security;

drop policy if exists "Anyone can read schedule" on public.schedule_lessons;
create policy "Anyone can read schedule"
  on public.schedule_lessons for select
  to anon, authenticated using (true);

drop policy if exists "Admins can insert schedule" on public.schedule_lessons;
create policy "Admins can insert schedule"
  on public.schedule_lessons for insert
  to authenticated
  with check (exists (select 1 from public.admin_users a where a.user_id = auth.uid()));

drop policy if exists "Admins can update schedule" on public.schedule_lessons;
create policy "Admins can update schedule"
  on public.schedule_lessons for update
  to authenticated
  using (exists (select 1 from public.admin_users a where a.user_id = auth.uid()))
  with check (exists (select 1 from public.admin_users a where a.user_id = auth.uid()));

drop policy if exists "Admins can delete schedule" on public.schedule_lessons;
create policy "Admins can delete schedule"
  on public.schedule_lessons for delete
  to authenticated
  using (exists (select 1 from public.admin_users a where a.user_id = auth.uid()));

drop policy if exists "Users can read own admin status" on public.admin_users;
create policy "Users can read own admin status"
  on public.admin_users for select
  to authenticated using (user_id = auth.uid());

drop policy if exists "Anyone can read change history" on public.schedule_change_log;
create policy "Anyone can read change history"
  on public.schedule_change_log for select
  to anon, authenticated using (true);

create or replace function public.log_schedule_change()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if TG_OP = 'INSERT' then
    insert into public.schedule_change_log
      (changed_by, weekday, lesson_number, action, new_subject, new_starts_at, new_ends_at)
    values
      (auth.uid(), NEW.weekday, NEW.lesson_number, 'INSERT', NEW.subject, NEW.starts_at, NEW.ends_at);
    NEW.updated_at := now();
    NEW.updated_by := auth.uid();
    return NEW;
  elsif TG_OP = 'UPDATE' then
    insert into public.schedule_change_log
      (changed_by, weekday, lesson_number, action, old_subject, new_subject,
       old_starts_at, new_starts_at, old_ends_at, new_ends_at)
    values
      (auth.uid(), NEW.weekday, NEW.lesson_number, 'UPDATE', OLD.subject, NEW.subject,
       OLD.starts_at, NEW.starts_at, OLD.ends_at, NEW.ends_at);
    NEW.updated_at := now();
    NEW.updated_by := auth.uid();
    return NEW;
  else
    insert into public.schedule_change_log
      (changed_by, weekday, lesson_number, action, old_subject, old_starts_at, old_ends_at)
    values
      (auth.uid(), OLD.weekday, OLD.lesson_number, 'DELETE', OLD.subject, OLD.starts_at, OLD.ends_at);
    return OLD;
  end if;
end;
$$;

drop trigger if exists schedule_lessons_audit on public.schedule_lessons;
create trigger schedule_lessons_audit
  before insert or update or delete on public.schedule_lessons
  for each row execute function public.log_schedule_change();

-- Initial timetable copied from the current app.
insert into public.schedule_lessons (weekday, lesson_number, subject, starts_at, ends_at)
values
  (1,1,'Разговоры о важном','08:00','08:40'),
  (1,2,'Русский язык','08:45','09:25'),
  (1,3,'Родной язык','09:35','10:15'),
  (1,4,'Алгебра','10:25','11:05'),
  (1,5,'Башкирский язык','11:15','11:55'),
  (1,6,'Химия','12:05','12:45'),
  (1,7,'География','12:50','13:30'),
  (2,1,'Геометрия','08:00','08:40'),
  (2,2,'Вероятность и статистика','08:45','09:25'),
  (2,3,'Литература','09:35','10:15'),
  (2,4,'Физкультура','10:25','11:05'),
  (2,5,'Английский язык','11:15','11:55'),
  (2,6,'Физика','12:05','12:45'),
  (2,7,'Труд','12:50','13:30'),
  (3,1,'Алгебра','08:00','08:40'),
  (3,2,'Биология','08:45','09:25'),
  (3,3,'Русский язык','09:35','10:15'),
  (3,4,'Родная литература','10:25','11:05'),
  (3,5,'Химия','11:15','11:55'),
  (3,6,'История','12:05','12:45'),
  (3,7,'ОБЗР','12:50','13:30'),
  (4,1,'Литература','08:00','08:40'),
  (4,2,'Геометрия','08:45','09:25'),
  (4,3,'География','09:35','10:15'),
  (4,4,'Физика','10:25','11:05'),
  (4,5,'Английский язык','11:15','11:55'),
  (4,6,'Физкультура / Музыка','12:05','12:45'),
  (4,7,'История','12:50','13:30'),
  (5,1,'Алгебра','08:00','08:40'),
  (5,2,'Информатика','08:45','09:25'),
  (5,3,'Биология','09:35','10:15'),
  (5,4,'Английский язык','10:25','11:05'),
  (5,5,'Русский язык','11:15','11:55'),
  (5,6,'История','12:05','12:45')
on conflict (weekday, lesson_number) do nothing;
