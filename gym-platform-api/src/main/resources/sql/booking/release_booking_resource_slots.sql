UPDATE booking.booking_resource_slot
SET released_at = :releasedAt
WHERE booking_id = :bookingId
  AND released_at IS NULL
