SELECT id,
       ticket_code,
       member_id,
       branch_id,
       category,
       priority,
       status,
       assigned_to,
       description,
       resolution,
       created_at,
       updated_at,
       count(*) OVER () AS total_count
FROM crm.crm_ticket
WHERE branch_id = :branchId
  AND (
      :keyword = ''
      OR ticket_code ILIKE '%' || :keyword || '%'
      OR category ILIKE '%' || :keyword || '%'
      OR description ILIKE '%' || :keyword || '%'
  )
  AND (:status IS NULL OR status = :status)
  AND (:priority IS NULL OR priority = :priority)
  AND (:assignedTo IS NULL OR assigned_to = :assignedTo)
ORDER BY created_at DESC, id DESC
LIMIT :limit OFFSET :offset
