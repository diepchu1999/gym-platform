UPDATE groupclass.class_pass
SET remaining_sessions = remaining_sessions - 1,
    status = CASE
        WHEN remaining_sessions = 1 THEN 'USED_UP'
        ELSE status
    END
WHERE id = :passId
  AND member_id = :memberId
  AND status = 'ACTIVE'
  AND remaining_sessions > 0
  AND (class_type_scope IS NULL OR class_type_scope = :classTypeId)
  AND (valid_from IS NULL OR valid_from <= :consumedAt)
  AND (valid_to IS NULL OR valid_to > :consumedAt)
