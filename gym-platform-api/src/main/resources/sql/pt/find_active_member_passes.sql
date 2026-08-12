SELECT
    pass.code AS pass_code,
    tier.code AS trainer_tier_code,
    tier.name AS trainer_tier_name,
    pass.total_sessions,
    pass.remaining_sessions,
    pass.valid_from,
    pass.valid_to,
    pass.status
FROM pt.pt_session_pass pass
JOIN pt.trainer_tier tier ON tier.id = pass.trainer_tier_scope_id
WHERE pass.member_id = :memberId
  AND pass.status = 'ACTIVE'
  AND pass.valid_from <= :at
  AND pass.valid_to > :at
ORDER BY pass.valid_to ASC, pass.id ASC
