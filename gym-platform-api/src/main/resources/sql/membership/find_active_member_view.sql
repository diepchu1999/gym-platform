SELECT
    membership_row.code,
    plan.code AS package_plan_code,
    plan.name AS package_plan_name,
    plan.package_type,
    membership_row.status,
    membership_row.effective_from,
    membership_row.effective_to
FROM membership.membership membership_row
JOIN membership.package_plan plan ON plan.id = membership_row.package_plan_id
WHERE membership_row.member_id = :memberId
  AND membership_row.status = 'ACTIVE'
  AND (membership_row.effective_from IS NULL OR membership_row.effective_from <= now())
  AND (membership_row.effective_to IS NULL OR membership_row.effective_to >= now())
ORDER BY membership_row.effective_to DESC NULLS FIRST, membership_row.id DESC
LIMIT 1
