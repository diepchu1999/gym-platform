SELECT EXISTS (
           SELECT 1
           FROM membership.membership membership_row
           JOIN membership.package_plan plan
             ON plan.id = membership_row.package_plan_id
           WHERE membership_row.member_id = :memberId
             AND membership_row.status = 'ACTIVE'
             AND (membership_row.effective_from IS NULL OR membership_row.effective_from <= :at)
             AND (membership_row.effective_to IS NULL OR membership_row.effective_to > :at)
             AND plan.is_vip
       ) AS is_vip,
       COALESCE((
           SELECT max(COALESCE(plan.private_room_minutes_per_month, 0))
           FROM membership.membership membership_row
           JOIN membership.package_plan plan
             ON plan.id = membership_row.package_plan_id
           WHERE membership_row.member_id = :memberId
             AND membership_row.status = 'ACTIVE'
             AND (membership_row.effective_from IS NULL OR membership_row.effective_from <= :at)
             AND (membership_row.effective_to IS NULL OR membership_row.effective_to > :at)
             AND plan.is_vip
       ), 0) AS minutes_per_month
