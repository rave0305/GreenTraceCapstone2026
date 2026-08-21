-- Android application IDs live under application-evidence/applications/{user}/{application}.
drop policy if exists "android users upload own application evidence" on storage.objects;
drop policy if exists "android users and admins read application evidence" on storage.objects;

create policy "android users upload own application evidence"
on storage.objects for insert to authenticated
with check (
  bucket_id = 'application-evidence'
  and (storage.foldername(name))[1] = 'applications'
  and (storage.foldername(name))[2] = auth.uid()::text
);

create policy "android users and admins read application evidence"
on storage.objects for select to authenticated
using (
  bucket_id = 'application-evidence'
  and (storage.foldername(name))[1] = 'applications'
  and (
    (storage.foldername(name))[2] = auth.uid()::text
    or public.is_admin()
  )
);
