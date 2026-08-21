-- Keep Supabase Auth and UUID relationships, but use the PHP project's
-- familiar table name. This is a table rename only: credentials remain in
-- auth.users and public.users_tbl.id remains the matching UUID.

alter table public.profiles rename to users_tbl;

-- Existing chat/RPC functions in earlier migrations refer to `profiles`.
-- This compatibility view keeps them working while all application code moves
-- to the real users_tbl table. It is a view, not a second user table.
create view public.profiles
with (security_invoker = true)
as select * from public.users_tbl;

-- A PL/pgSQL trigger body is text and is not rewritten automatically by an
-- ALTER TABLE RENAME, so point new Auth accounts at users_tbl explicitly.
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer set search_path = ''
as $$
begin
  insert into public.users_tbl (id, first_name, last_name, phone_number)
  values (
    new.id,
    coalesce(new.raw_user_meta_data ->> 'first_name', ''),
    coalesce(new.raw_user_meta_data ->> 'last_name', ''),
    new.raw_user_meta_data ->> 'phone_number'
  );
  return new;
end;
$$;
