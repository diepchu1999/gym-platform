INSERT INTO massage.massage_booking (
    booking_id,
    massage_service_id,
    massage_room_id,
    massage_staff_id,
    free_quota_used,
    paid_amount,
    weekly_usage_id,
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
    :currency
)
RETURNING id
