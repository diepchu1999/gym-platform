UPDATE booking.booking_resource_slot
SET released_at = :releasedAt
WHERE booking_id = :bookingId
  AND resource_type = :resourceType
  AND resource_id = :resourceId
  AND released_at IS NULL
