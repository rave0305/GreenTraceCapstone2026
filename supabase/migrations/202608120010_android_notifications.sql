-- Android notification inbox and automatic event notifications.
alter table public.notifications add column if not exists destination text;
alter table public.notifications add column if not exists entity_id bigint;
alter table public.notifications add column if not exists metadata jsonb not null default '{}'::jsonb;

create index if not exists notifications_unread_idx
on public.notifications(user_id, created_at desc) where archived = false and is_read = false;

create or replace function public.list_my_notifications()
returns table (
  id bigint, type text, title text, message text, destination text, entity_id bigint,
  is_read boolean, archived boolean, created_at timestamptz
) language sql stable security invoker set search_path = '' as $$
  select n.id, n.type, n.title, n.message, n.destination, n.entity_id,
    n.is_read, n.archived, n.created_at
  from public.notifications n
  where n.user_id = auth.uid() and n.archived = false
  order by n.created_at desc limit 200;
$$;

create or replace function public.mark_all_notifications_read()
returns void language sql security invoker set search_path = '' as $$
  update public.notifications set is_read = true
  where user_id = auth.uid() and archived = false and is_read = false;
$$;

grant execute on function public.list_my_notifications() to authenticated;
grant execute on function public.mark_all_notifications_read() to authenticated;

create or replace function public.notify_report_event()
returns trigger language plpgsql security definer set search_path = '' as $$
begin
  if tg_op = 'INSERT' then
    if new.user_id is not null then
      insert into public.notifications(user_id,type,title,message,destination,entity_id)
      values(new.user_id,'report','Report Submitted','Your ' || new.issue_type || ' report was submitted and is pending review.','report',new.id);
    end if;
    insert into public.notifications(user_id,type,title,message,destination,entity_id)
    select p.id,'report','New Report Submitted','A new ' || new.issue_type || ' report was submitted.','report',new.id
    from public.profiles p where p.role in ('admin','super_admin') and p.archived=false and p.id is distinct from new.user_id;
  elsif new.status is distinct from old.status and new.user_id is not null then
    insert into public.notifications(user_id,type,title,message,destination,entity_id)
    values(new.user_id,'report','Report Update','Your ' || new.issue_type || ' report is now ' || new.status::text || '.','report',new.id);
  end if;
  return new;
end; $$;
drop trigger if exists reports_notification_events on public.reports;
create trigger reports_notification_events after insert or update of status on public.reports
for each row execute function public.notify_report_event();

create or replace function public.notify_application_event()
returns trigger language plpgsql security definer set search_path = '' as $$
declare activity_title text;
begin
  select title into activity_title from public.activities where id=new.activity_id;
  if tg_op = 'INSERT' then
    insert into public.notifications(user_id,type,title,message,destination,entity_id)
    values(new.user_id,'application','Application Submitted','Your application for ' || coalesce(activity_title,'an activity') || ' is pending review.','activity',new.activity_id);
    insert into public.notifications(user_id,type,title,message,destination,entity_id)
    select p.id,'application','New Volunteer Application',new.full_name || ' applied for ' || coalesce(activity_title,'an activity') || '.','applications',new.id
    from public.profiles p where p.role in ('admin','super_admin') and p.archived=false and p.id<>new.user_id;
  elsif new.status is distinct from old.status then
    insert into public.notifications(user_id,type,title,message,destination,entity_id)
    values(new.user_id,'application',initcap(new.status::text) || ' Application','Your application for ' || coalesce(activity_title,'an activity') || ' was ' || new.status::text || '.','activity',new.activity_id);
  end if;
  return new;
end; $$;
drop trigger if exists applications_notification_events on public.volunteer_applications;
create trigger applications_notification_events after insert or update of status on public.volunteer_applications
for each row execute function public.notify_application_event();

create or replace function public.notify_new_activity()
returns trigger language plpgsql security definer set search_path = '' as $$
begin
  insert into public.notifications(user_id,type,title,message,destination,entity_id)
  select p.id,'activity','New Activity!','A new activity "' || new.title || '" has been added. Come join and apply!','activity',new.id
  from public.profiles p where p.archived=false and p.role='user';
  return new;
end; $$;
drop trigger if exists activities_create_notifications on public.activities;
create trigger activities_create_notifications after insert on public.activities
for each row execute function public.notify_new_activity();

create or replace function public.notify_new_direct_member()
returns trigger language plpgsql security definer set search_path = '' as $$
declare conversation_type public.chat_conversation_type; member_count integer; sender_name text;
begin
  select type into conversation_type from public.chat_conversations where id=new.conversation_id;
  if conversation_type <> 'direct' then return new; end if;
  select count(*) into member_count from public.chat_conversation_members where conversation_id=new.conversation_id and left_at is null;
  if member_count = 2 then
    select coalesce(nullif(trim(p.first_name || ' ' || p.last_name),''),'A GreenTrace member') into sender_name
    from public.chat_conversation_members cm join public.profiles p on p.id=cm.user_id
    where cm.conversation_id=new.conversation_id and cm.user_id<>new.user_id limit 1;
    insert into public.notifications(user_id,type,title,message,destination,entity_id)
    values(new.user_id,'message','New Message',sender_name || ' started a conversation with you. Say hello!','conversation',new.conversation_id);
  end if;
  return new;
end; $$;
drop trigger if exists direct_member_create_notification on public.chat_conversation_members;
create trigger direct_member_create_notification after insert on public.chat_conversation_members
for each row execute function public.notify_new_direct_member();
