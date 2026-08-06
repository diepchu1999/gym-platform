INSERT INTO booking.booking_interruption (
    booking_id,
    reason,
    resolution,
    approval_status,
    restoration_eligible,
    refund_eligible,
    quota_restoration_eligible,
    previous_resource_type,
    previous_resource_id,
    replacement_resource_type,
    replacement_resource_id,
    created_by_staff_id,
    occurred_at
) VALUES (
    :bookingId,
    :reason,
    :resolution,
    :approvalStatus,
    :restorationEligible,
    :refundEligible,
    :quotaRestorationEligible,
    :previousResourceType,
    :previousResourceId,
    :replacementResourceType,
    :replacementResourceId,
    :createdByStaffId,
    :occurredAt
)
RETURNING interruption_code, created_at
