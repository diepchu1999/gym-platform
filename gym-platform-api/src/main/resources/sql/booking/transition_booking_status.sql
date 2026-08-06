UPDATE booking.booking
SET status = :targetStatus,
    version = version + 1
WHERE booking_code = :bookingCode
  AND status = :expectedStatus
RETURNING id, booking_code, status
