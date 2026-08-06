UPDATE booking.booking
SET status = 'ABORTED',
    version = version + 1
WHERE booking_code = :bookingCode
  AND status = :expectedStatus
  AND :occurredAt >= start_time
  AND :occurredAt < end_time
RETURNING id, booking_code, status
