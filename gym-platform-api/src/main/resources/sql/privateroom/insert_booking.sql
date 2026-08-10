INSERT INTO privateroom.private_room_booking (
    booking_id,
    private_room_id,
    member_id,
    private_room_quota_id,
    duration_minutes,
    quota_minutes,
    paid_minutes,
    paid_extra_amount,
    hourly_price_snapshot,
    currency,
    payment_hold_expires_at
)
VALUES (
    :bookingId,
    :privateRoomId,
    :memberId,
    :quotaId,
    :durationMinutes,
    :quotaMinutes,
    :paidMinutes,
    :paidAmount,
    :hourlyPriceSnapshot,
    :currency,
    :paymentHoldExpiresAt
)
RETURNING id
