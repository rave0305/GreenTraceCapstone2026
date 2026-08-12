-- Add functional public/private selection to Android channel creation.
drop function if exists public.create_chat_channel(text, text, text);

create function public.create_chat_channel(
  channel_name text,
  channel_description text default '',
  channel_category text default 'others',
  channel_visibility text default 'public'
)
returns table (conversation_id bigint)
language plpgsql security definer set search_path = '' as $$
declare clean_name text; clean_slug text; new_id bigint;
  selected_category public.chat_category; selected_visibility public.chat_visibility;
begin
  if auth.uid() is null or not public.is_admin() then raise exception 'Only administrators can create channels'; end if;
  clean_name := lower(btrim(channel_name));
  if clean_name = '' or length(clean_name) > 100 then raise exception 'Channel name must be between 1 and 100 characters'; end if;
  clean_slug := trim(both '-' from regexp_replace(clean_name, '[^a-z0-9]+', '-', 'g'));
  if clean_slug = '' then raise exception 'Channel name must contain letters or numbers'; end if;
  selected_category := case channel_category when 'activities' then 'activities'::public.chat_category
    when 'reporting' then 'reporting'::public.chat_category else 'others'::public.chat_category end;
  selected_visibility := case when channel_visibility = 'private' then 'private'::public.chat_visibility
    else 'public'::public.chat_visibility end;

  insert into public.chat_conversations(type, name, slug, description, visibility, category, created_by)
  values ('channel', clean_name, clean_slug, nullif(btrim(channel_description), ''), selected_visibility, selected_category, auth.uid())
  returning id into new_id;

  if selected_visibility = 'public' then
    insert into public.chat_conversation_members(conversation_id, user_id, member_role)
    select new_id, p.id, case when p.id = auth.uid() then 'owner'::public.chat_member_role
      when p.role in ('admin', 'super_admin') then 'admin'::public.chat_member_role else 'member'::public.chat_member_role end
    from public.profiles p where p.archived = false on conflict do nothing;
  else
    insert into public.chat_conversation_members(conversation_id, user_id, member_role)
    values (new_id, auth.uid(), 'owner');
  end if;
  return query select new_id;
end;
$$;

revoke all on function public.create_chat_channel(text, text, text, text) from public;
grant execute on function public.create_chat_channel(text, text, text, text) to authenticated;
