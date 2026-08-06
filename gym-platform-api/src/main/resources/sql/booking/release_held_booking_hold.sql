UPDATE booking.booking_hold
SET status = 'RELEASED'
WHERE booking_id = :bookingId
  AND status = 'HELD'
