INSERT INTO massage.massage_booking (
    booking_id,
    massage_service_id,
    massage_room_id,
    massage_staff_id,
    free_quota_used,
    paid_amount,
    weekly_usage_id,
    recovery_credit_id,
    source_vip_membership_id,
    source_vip_valid_to,
    currency
)
VALUES (
    :bookingId,
    :serviceId,
    :roomId,
    :staffId,
    :freeQuotaUsed,
    :paidAmount,
    :weeklyUsageId,
    :recoveryCreditId,
    :sourceVipMembershipId,
    :sourceVipValidTo,
    :currency
)
RETURNING id
