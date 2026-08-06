UPDATE booking.booking
SET status = 'WAITING_CUSTOMER_CONFIRMATION',
    customer_confirmation_deadline = :deadline,
    version = version + 1
WHERE booking_code = :bookingCode
  AND status = 'CONFIRMED'
RETURNING id, booking_code, status
