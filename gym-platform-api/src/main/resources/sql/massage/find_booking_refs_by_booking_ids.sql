SELECT
    massage_booking.booking_id,
    service.code AS service_code,
    service.name AS service_name,
    room.code AS room_code,
    room.name AS room_name,
    service.internal_duration_minutes AS duration_minutes,
    massage_booking.free_quota_used
FROM massage.massage_booking massage_booking
JOIN massage.massage_service service ON service.id = massage_booking.massage_service_id
JOIN massage.massage_room room ON room.id = massage_booking.massage_room_id
WHERE massage_booking.booking_id IN (:bookingIds)
