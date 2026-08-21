-- Surface the existing per-user read receipts to message senders.
drop function if exists public.get_chat_messages(bigint, timestamptz, integer);

create function public.get_chat_messages(
  target_conversation_id bigint,
  before_time timestamptz default null,
  page_size integer default 40
)
returns table (
  id bigint, conversation_id bigint, sender_id uuid, sender_name text, sender_avatar_url text,
  message_type text, content text, reply_to_id bigint, is_pinned boolean, edited_at timestamptz,
  receipt_status text, created_at timestamptz
)
language plpgsql
stable
security definer
set search_path = ''
as $$
begin
  if auth.uid() is null or not public.is_chat_member(target_conversation_id, auth.uid()) then
    raise exception 'Not a conversation member';
  end if;

  return query
  select
    m.id,
    m.conversation_id,
    m.sender_id,
    case
      when m.sender_id is null then 'System'
      else coalesce(
        nullif(trim(concat_ws(' ', p.first_name, p.last_name)), ''),
        'Unknown user'
      )
    end as sender_name,
    p.avatar_url as sender_avatar_url,
    m.message_type::text,
    m.content,
    m.reply_to_id,
    m.is_pinned,
    m.edited_at,
    case
      when m.sender_id = auth.uid() and exists (
        select 1
        from public.chat_message_reads receipt
        where receipt.message_id = m.id
          and receipt.user_id <> m.sender_id
      ) then 'read'
      when m.sender_id = auth.uid() then 'sent'
      else null
    end as receipt_status,
    m.created_at
  from public.chat_messages m
  left join public.profiles p on p.id = m.sender_id
  where m.conversation_id = target_conversation_id
    and m.archived = false
    and (before_time is null or m.created_at < before_time)
  order by m.created_at desc
  limit least(greatest(page_size, 1), 100);
end;
$$;

revoke all on function public.get_chat_messages(bigint, timestamptz, integer) from public;
grant execute on function public.get_chat_messages(bigint, timestamptz, integer) to authenticated;
