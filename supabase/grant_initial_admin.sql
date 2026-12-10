-- Grant administrator access to the first app owner.
-- Run in Supabase SQL Editor after creating the Auth user.
insert into public.admin_users (user_id)
values ('a0f26566-cdba-4056-b7ef-e1c3bbda0d48'::uuid)
on conflict (user_id) do nothing;
