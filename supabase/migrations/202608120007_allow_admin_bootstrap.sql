-- Allow trusted direct database operations (Dashboard SQL Editor/migrations) to
-- bootstrap administrators, while still preventing authenticated app users from
-- modifying their own role or archive status.
create or replace function public.protect_profile_privileges()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
  if (
    new.role is distinct from old.role
    or new.archived is distinct from old.archived
    or new.archived_at is distinct from old.archived_at
  )
  and auth.uid() is not null
  and not public.is_admin() then
    raise exception 'Only an administrator can change profile privileges';
  end if;
  return new;
end;
$$;
