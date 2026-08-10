SELECT session_pass.id,
       session_pass.code,
       session_pass.member_id,
       session_pass.trainer_tier_scope_id AS trainer_tier_id,
       tier.code AS trainer_tier_code,
       session_pass.total_sessions,
       session_pass.remaining_sessions,
       session_pass.valid_from,
       session_pass.valid_to,
       session_pass.status,
       session_pass.source_order_id
FROM pt.pt_session_pass session_pass
JOIN pt.trainer_tier tier ON tier.id = session_pass.trainer_tier_scope_id
WHERE session_pass.source_order_id = :sourceOrderId
