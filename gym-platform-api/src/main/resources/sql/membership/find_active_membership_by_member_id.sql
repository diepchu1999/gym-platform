SELECT
    m.id,
    m.code,
    m.package_plan_id,
    m.status,
    m.effective_to,
    pp.package_type,
    pp.daily_checkin_limit
FROM membership.membership m
         JOIN membership.package_plan pp ON pp.id = m.package_plan_id
WHERE m.member_id = :memberId
  AND m.status = 'ACTIVE'
  AND (m.effective_from IS NULL OR m.effective_from <= now())
  AND (m.effective_to IS NULL OR m.effective_to >= now())
ORDER BY m.effective_to DESC NULLS FIRST, m.id DESC
LIMIT 1
