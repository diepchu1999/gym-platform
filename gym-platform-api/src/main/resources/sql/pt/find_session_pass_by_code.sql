SELECT session_pass.id,
       session_pass.code,
       session_pass.member_id,
       session_pass.trainer_tier_scope_id,
       tier.code AS trainer_tier_code,
       tier.name AS trainer_tier_name,
       session_pass.total_sessions,
       session_pass.remaining_sessions,
       session_pass.valid_from,
       session_pass.valid_to,
       session_pass.status
FROM pt.pt_session_pass session_pass
JOIN pt.trainer_tier tier ON tier.id = session_pass.trainer_tier_scope_id
WHERE session_pass.code = :code
