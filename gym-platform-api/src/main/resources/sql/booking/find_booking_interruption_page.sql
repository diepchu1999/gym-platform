SELECT interruption.id,
       interruption.interruption_code,
       interruption.booking_id,
       booking.booking_code,
       booking.booking_type,
       booking.member_id,
       booking.branch_id,
       interruption.reason,
       interruption.resolution,
       interruption.approval_status,
       interruption.restoration_eligible,
       interruption.refund_eligible,
       interruption.quota_restoration_eligible,
       interruption.created_by_staff_id,
       interruption.reviewed_by_staff_id,
       interruption.occurred_at,
       interruption.reviewed_at,
       interruption.decision_reason,
       interruption.source_group_incident_code,
       count(*) OVER() AS total_count
FROM booking.booking_interruption interruption
JOIN booking.booking booking ON booking.id = interruption.booking_id
WHERE booking.branch_id = :branchId
  AND (:approvalStatus IS NULL OR interruption.approval_status = :approvalStatus)
ORDER BY interruption.occurred_at ASC, interruption.id ASC
LIMIT :size OFFSET :offset
