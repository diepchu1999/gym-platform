INSERT INTO pt.pt_session_pass (
    member_id,
    trainer_tier_scope_id,
    total_sessions,
    remaining_sessions,
    valid_from,
    valid_to,
    status,
    source_order_id
)
VALUES (
    :memberId,
    :trainerTierId,
    :totalSessions,
    :totalSessions,
    :validFrom,
    :validTo,
    'ACTIVE',
    :sourceOrderId
)
ON CONFLICT (source_order_id) DO NOTHING
RETURNING id, code
