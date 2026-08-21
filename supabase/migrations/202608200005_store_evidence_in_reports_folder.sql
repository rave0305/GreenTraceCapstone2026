-- Android report evidence lives under report-evidence/reports/{user}/{report}.
insert into storage.buckets (id, name, public)
values ('report-evidence', 'report-evidence', false)
on conflict (id) do update set public = false;

create policy "android users upload own report evidence"
on storage.objects for insert to authenticated
with check (
  bucket_id = 'report-evidence'
  and (storage.foldername(name))[1] = 'reports'
  and (storage.foldername(name))[2] = auth.uid()::text
);

create policy "android users and admins read report evidence"
on storage.objects for select to authenticated
using (
  bucket_id = 'report-evidence'
  and (storage.foldername(name))[1] = 'reports'
  and (
    (storage.foldername(name))[2] = auth.uid()::text
    or public.is_admin()
  )
);
