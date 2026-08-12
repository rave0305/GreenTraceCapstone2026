-- Allow authenticated users to discover other active profiles for private messages.
-- The function exposes only chat-safe fields and keeps the profiles table itself protected by RLS.
create or replace function public.list_chat_people(search_text text default '')
returns table (id uuid, name text, barangay text, role text, avatar_url text)
language sql
stable
security definer
set search_path = ''
as $$
  select
    p.id,
    coalesce(nullif(trim(p.first_name || ' ' || p.last_name), ''), 'GreenTrace member') as name,
    b.name as barangay,
    p.role::text as role,
    p.avatar_url
  from public.profiles p
  left join public.barangays b on b.id = p.barangay_id
  where auth.uid() is not null
    and p.id <> auth.uid()
    and p.archived = false
    and (
      coalesce(btrim(search_text), '') = ''
      or concat_ws(' ', p.first_name, p.last_name) ilike '%' || btrim(search_text) || '%'
    )
  order by p.first_name, p.last_name
  limit 50;
$$;

revoke all on function public.list_chat_people(text) from public;
grant execute on function public.list_chat_people(text) to authenticated;
