SELECT event_type, actor_type, note, created_at
FROM booking.booking_event
WHERE booking_id = :bookingId
ORDER BY created_at, id
