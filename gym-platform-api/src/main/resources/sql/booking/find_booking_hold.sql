SELECT expires_at, status, created_at
FROM booking.booking_hold
WHERE booking_id = :bookingId
