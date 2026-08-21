-- The project already uses this private bucket for volunteer application evidence.
insert into storage.buckets (id, name, public)
values ('application-evidence', 'application-evidence', false)
on conflict (id) do update set public = false;

create policy "android users upload own application evidence"
on storage.objects for insert to authenticated
with check (
  bucket_id = 'application-evidence'
  and (storage.foldername(name))[1] = auth.uid()::text
);

create policy "android users and admins read application evidence"
on storage.objects for select to authenticated
using (
  bucket_id = 'application-evidence'
  and (
    (storage.foldername(name))[1] = auth.uid()::text
    or public.is_admin()
  )
);
