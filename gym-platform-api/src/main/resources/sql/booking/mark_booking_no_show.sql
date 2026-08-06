UPDATE booking.booking
SET status = 'NO_SHOW',
    no_show_at = :noShowAt,
    customer_confirmation_deadline = COALESCE(customer_confirmation_deadline, :deadline),
    version = version + 1
WHERE booking_code = :bookingCode
  AND status = :expectedStatus
RETURNING id, booking_code, status
