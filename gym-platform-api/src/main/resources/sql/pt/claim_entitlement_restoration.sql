UPDATE pt.pt_booking
SET entitlement_restored_at = :restoredAt
WHERE booking_id = :bookingId
  AND entitlement_restored_at IS NULL
