-- Restore the web-app behavior: notify when a new DM conversation starts,
-- but do not create a general notification for every chat message.
drop trigger if exists chat_messages_create_notifications on public.chat_messages;
drop function if exists public.notify_chat_message();
