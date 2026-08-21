-- Create an in-app notification for every new chat message.
create or replace function public.notify_chat_message()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
declare
  sender_name text;
  conversation_title text;
  conversation_type public.chat_conversation_type;
begin
  if new.sender_id is null or new.archived or new.message_type = 'system' then
    return new;
  end if;

  select coalesce(nullif(trim(p.first_name || ' ' || p.last_name), ''), 'A GreenTrace member')
  into sender_name from public.profiles p where p.id = new.sender_id;

  select c.type,
    case when c.type = 'channel' then '# ' || c.name else sender_name end
  into conversation_type, conversation_title
  from public.chat_conversations c where c.id = new.conversation_id;

  insert into public.notifications(
    user_id, type, title, message, destination, entity_id,
    metadata
  )
  select
    cm.user_id,
    'message',
    case when conversation_type = 'channel'
      then 'New message in ' || conversation_title
      else 'New message from ' || sender_name end,
    case when new.message_type = 'text'
      then sender_name || ': ' || left(new.content, 180)
      else sender_name || ' sent an attachment.' end,
    'conversation',
    new.conversation_id,
    jsonb_build_object(
      'conversation_type', conversation_type::text,
      'conversation_title', conversation_title,
      'sender_id', new.sender_id
    )
  from public.chat_conversation_members cm
  where cm.conversation_id = new.conversation_id
    and cm.user_id <> new.sender_id
    and cm.left_at is null
    and cm.is_archived = false
    and cm.is_muted = false;

  return new;
end;
$$;

drop trigger if exists chat_messages_create_notifications on public.chat_messages;
create trigger chat_messages_create_notifications
after insert on public.chat_messages
for each row execute function public.notify_chat_message();
