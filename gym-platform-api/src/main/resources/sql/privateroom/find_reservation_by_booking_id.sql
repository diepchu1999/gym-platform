SELECT id,
       booking_id,
       quota_id,
       reserved_minutes,
       expires_at,
       status,
       consumed_at,
       released_at
FROM privateroom.private_room_quota_reservation
WHERE booking_id = :bookingId
