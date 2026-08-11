SELECT id,
       note_code,
       branch_id,
       member_id,
       author_staff_id,
       note_type,
       note,
       created_at,
       count(*) OVER () AS total_count
FROM crm.crm_care_note
WHERE branch_id = :branchId
  AND member_id = :memberId
  AND (:noteType IS NULL OR note_type = :noteType)
ORDER BY created_at DESC, id DESC
LIMIT :limit OFFSET :offset
