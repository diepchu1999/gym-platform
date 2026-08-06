UPDATE booking.booking
SET status = 'CANCELLED',
    cancelled_by = :cancelledBy,
    cancellation_reason = :reason,
    version = version + 1
WHERE booking_code = :bookingCode
  AND status = :expectedStatus
RETURNING id, booking_code, status
