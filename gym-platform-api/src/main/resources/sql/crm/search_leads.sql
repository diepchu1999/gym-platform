SELECT id,
       code,
       branch_id,
       full_name,
       phone,
       email,
       source,
       interested_service,
       status,
       assigned_to,
       next_follow_up_at,
       converted_member_id,
       created_at,
       updated_at,
       count(*) OVER () AS total_count
FROM crm.crm_lead
WHERE branch_id = :branchId
  AND (
      :keyword = ''
      OR full_name ILIKE '%' || :keyword || '%'
      OR coalesce(phone, '') ILIKE '%' || :keyword || '%'
      OR coalesce(email, '') ILIKE '%' || :keyword || '%'
      OR code ILIKE '%' || :keyword || '%'
  )
  AND (:status IS NULL OR status = :status)
  AND (:assignedTo IS NULL OR assigned_to = :assignedTo)
ORDER BY created_at DESC, id DESC
LIMIT :limit OFFSET :offset
