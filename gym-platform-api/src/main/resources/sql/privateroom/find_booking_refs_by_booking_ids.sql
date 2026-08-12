SELECT
    room_booking.booking_id,
    room.code AS room_code,
    room.name AS room_name,
    room_booking.duration_minutes,
    room_booking.quota_minutes,
    room_booking.paid_minutes
FROM privateroom.private_room_booking room_booking
JOIN privateroom.private_room room ON room.id = room_booking.private_room_id
WHERE room_booking.booking_id IN (:bookingIds)
