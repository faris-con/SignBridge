-- SignBridge: accounts in Supabase Auth, messages in Postgres, one row per saved sentence.
-- Run this once in the Supabase SQL editor. It is safe to run again.

create table if not exists public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  email text,
  created_at timestamptz not null default now()
);

create table if not exists public.messages (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users (id) on delete cascade,
  text text not null check (length(trim(text)) > 0),
  created_at timestamptz not null default now()
);

create index if not exists messages_user_created_idx on public.messages (user_id, created_at desc);

-- Row level security: a signed-in user only ever sees and writes their own rows.
alter table public.profiles enable row level security;
alter table public.messages enable row level security;

drop policy if exists "profiles: owner can read" on public.profiles;
create policy "profiles: owner can read" on public.profiles
  for select using (auth.uid() = id);

drop policy if exists "messages: owner can read" on public.messages;
create policy "messages: owner can read" on public.messages
  for select using (auth.uid() = user_id);

drop policy if exists "messages: owner can insert" on public.messages;
create policy "messages: owner can insert" on public.messages
  for insert with check (auth.uid() = user_id);

drop policy if exists "messages: owner can delete" on public.messages;
create policy "messages: owner can delete" on public.messages
  for delete using (auth.uid() = user_id);

-- The API roles need the table privileges; the policies above decide which rows they reach.
grant select on public.profiles to authenticated;
grant select, insert, delete on public.messages to authenticated;

-- Every new auth user gets a profile row.
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  insert into public.profiles (id, email) values (new.id, new.email)
  on conflict (id) do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute procedure public.handle_new_user();
