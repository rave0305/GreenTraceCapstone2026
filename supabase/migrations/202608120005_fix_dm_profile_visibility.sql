-- The conversation summary must cross profile RLS to resolve the other DM participant.
-- It returns only chat-safe display fields and still scopes rows to auth.uid().
create or replace function public.list_chat_conversations()
returns table (
  id bigint, type text, title text, subtitle text, category text, last_message text,
  last_message_at timestamptz, unread_count bigint, is_muted boolean, is_pinned boolean,
  participant_avatar_url text, participant_role text
) language sql stable security definer set search_path = '' as $$
  select c.id, c.type::text,
    case when c.type = 'channel' then '# ' || c.name
      else coalesce(nullif(trim(other_profile.first_name || ' ' || other_profile.last_name), ''), 'Direct message') end,
    case when c.type = 'channel' then coalesce(c.description, c.category::text, 'Public channel')
      else coalesce(other_barangay.name, 'Barangay not set') end,
    c.category::text, latest.content, latest.created_at,
    (select count(*) from public.chat_messages unread
      where unread.conversation_id = c.id and unread.archived = false
        and unread.sender_id is distinct from auth.uid()
        and not exists (select 1 from public.chat_message_reads r
                        where r.message_id = unread.id and r.user_id = auth.uid())),
    mine.is_muted, mine.is_pinned,
    case when c.type = 'direct' then other_profile.avatar_url end,
    case when c.type = 'direct' then other_profile.role::text end
  from public.chat_conversation_members mine
  join public.chat_conversations c on c.id = mine.conversation_id
  left join lateral (
    select m.content, m.created_at from public.chat_messages m
    where m.conversation_id = c.id and m.archived = false
    order by m.created_at desc limit 1
  ) latest on true
  left join lateral (
    select p.* from public.chat_conversation_members om
    join public.profiles p on p.id = om.user_id
    where om.conversation_id = c.id and om.user_id <> auth.uid() and om.left_at is null
    limit 1
  ) other_profile on c.type = 'direct'
  left join public.barangays other_barangay on other_barangay.id = other_profile.barangay_id
  where auth.uid() is not null
    and mine.user_id = auth.uid()
    and mine.left_at is null
    and mine.is_archived = false
    and c.archived = false
  order by mine.is_pinned desc, latest.created_at desc nulls last, 3;
$$;

revoke all on function public.list_chat_conversations() from public;
grant execute on function public.list_chat_conversations() to authenticated;
