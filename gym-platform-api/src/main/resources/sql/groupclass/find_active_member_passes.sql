SELECT
    pass.code AS pass_code,
    class_type.code AS class_type_code,
    class_type.name AS class_type_name,
    pass.total_sessions,
    pass.remaining_sessions,
    pass.valid_from,
    pass.valid_to,
    pass.status
FROM groupclass.class_pass pass
LEFT JOIN groupclass.class_type class_type ON class_type.id = pass.class_type_scope
WHERE pass.member_id = :memberId
  AND pass.status = 'ACTIVE'
  AND (pass.valid_from IS NULL OR pass.valid_from <= :at)
  AND (pass.valid_to IS NULL OR pass.valid_to > :at)
ORDER BY pass.valid_to ASC NULLS LAST, pass.id ASC
