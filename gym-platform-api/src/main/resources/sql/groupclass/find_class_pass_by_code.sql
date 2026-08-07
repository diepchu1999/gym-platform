SELECT
    id,
    code,
    member_id,
    class_type_scope,
    total_sessions,
    remaining_sessions,
    valid_from,
    valid_to,
    status
FROM groupclass.class_pass
WHERE code = :code
