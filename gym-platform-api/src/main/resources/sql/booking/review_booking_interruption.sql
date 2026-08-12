UPDATE booking.booking_interruption
SET approval_status = :targetStatus,
    reviewed_by_staff_id = :reviewerStaffId,
    reviewed_at = :reviewedAt,
    decision_reason = :reason
WHERE interruption_code = :interruptionCode
  AND approval_status = :expectedStatus
