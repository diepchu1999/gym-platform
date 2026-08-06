UPDATE booking.booking_hold
SET status = 'CONSUMED'
WHERE booking_id = :bookingId
  AND status = 'HELD'
  AND expires_at > :consumedAt
