SELECT
    id,
    code,
    member_id,
    total_sessions,
    remaining_sessions,
    valid_from,
    valid_to,
    status,
    source_order_id
FROM groupclass.class_pass
WHERE source_order_id = :sourceOrderId
