-- Private identity-document storage for volunteer applications.
insert into storage.buckets (id, name, public)
values ('application-ids', 'application-ids', false)
on conflict (id) do update set public = false;

create policy "users upload own application IDs"
on storage.objects for insert to authenticated
with check (
  bucket_id = 'application-ids'
  and (storage.foldername(name))[1] = auth.uid()::text
);

create policy "users and admins read application IDs"
on storage.objects for select to authenticated
using (
  bucket_id = 'application-ids'
  and (
    (storage.foldername(name))[1] = auth.uid()::text
    or public.is_admin()
  )
);

alter table public.application_photos enable row level security;

create policy "applicants add own application photos"
on public.application_photos for insert to authenticated
with check (
  exists (
    select 1 from public.volunteer_applications application
    where application.id = application_id
      and application.user_id = auth.uid()
  )
);

create policy "applicants and admins read application photos"
on public.application_photos for select to authenticated
using (
  public.is_admin()
  or exists (
    select 1 from public.volunteer_applications application
    where application.id = application_id
      and application.user_id = auth.uid()
  )
);
