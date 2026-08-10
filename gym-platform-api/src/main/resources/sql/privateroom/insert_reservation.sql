INSERT INTO privateroom.private_room_quota_reservation (
    booking_id,
    quota_id,
    reserved_minutes,
    expires_at
)
VALUES (
    :bookingId,
    :quotaId,
    :reservedMinutes,
    :expiresAt
)
