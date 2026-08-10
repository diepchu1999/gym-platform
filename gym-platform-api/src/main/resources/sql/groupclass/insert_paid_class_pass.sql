INSERT INTO groupclass.class_pass (
    member_id,
    class_type_scope,
    total_sessions,
    remaining_sessions,
    valid_from,
    valid_to,
    status,
    source_order_id
) VALUES (
    :memberId,
    NULL,
    :totalSessions,
    :totalSessions,
    :validFrom,
    :validTo,
    'ACTIVE',
    :sourceOrderId
)
ON CONFLICT (source_order_id)
    WHERE source_order_id IS NOT NULL
    DO NOTHING
RETURNING id, code
