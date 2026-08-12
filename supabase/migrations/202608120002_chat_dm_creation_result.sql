-- Incremental follow-up: return a row that PostgREST clients can decode reliably.
drop function if exists public.create_direct_conversation(uuid);

create function public.create_direct_conversation(target_user_id uuid)
returns table (conversation_id bigint)
language plpgsql security definer set search_path = '' as $$
declare found_id bigint; new_id bigint;
begin
  if auth.uid() is null or target_user_id = auth.uid() then
    raise exception 'Invalid recipient';
  end if;
  if not exists (select 1 from public.profiles where id = target_user_id and archived = false) then
    raise exception 'Recipient not found';
  end if;
  select c.id into found_id from public.chat_conversations c
  where c.type = 'direct' and c.archived = false
    and public.is_chat_member(c.id, auth.uid()) and public.is_chat_member(c.id, target_user_id)
    and (select count(*) from public.chat_conversation_members cm
         where cm.conversation_id = c.id and cm.left_at is null) = 2
  limit 1;
  if found_id is not null then
    return query select found_id;
    return;
  end if;
  insert into public.chat_conversations(type) values ('direct') returning id into new_id;
  insert into public.chat_conversation_members(conversation_id, user_id)
  values (new_id, auth.uid()), (new_id, target_user_id);
  return query select new_id;
end;
$$;

grant execute on function public.create_direct_conversation(uuid) to authenticated;
