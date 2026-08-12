SELECT source.membership_id IS NOT NULL AS is_vip,
       COALESCE(source.free_sessions_per_week, 0) AS free_sessions_per_week,
       source.membership_id,
       source.effective_to
FROM (VALUES (1)) anchor(value)
LEFT JOIN LATERAL (
    SELECT membership_row.id AS membership_id,
           membership_row.effective_to,
           COALESCE(plan.massage_free_per_week, 0) AS free_sessions_per_week
    FROM membership.membership membership_row
    JOIN membership.package_plan plan
      ON plan.id = membership_row.package_plan_id
    WHERE membership_row.member_id = :memberId
      AND membership_row.status = 'ACTIVE'
      AND (membership_row.effective_from IS NULL OR membership_row.effective_from <= :at)
      AND (membership_row.effective_to IS NULL OR membership_row.effective_to > :at)
      AND plan.is_vip
    ORDER BY COALESCE(plan.massage_free_per_week, 0) DESC,
             membership_row.effective_to DESC NULLS FIRST,
             membership_row.id
    LIMIT 1
) source ON true
