UPDATE booking.booking
SET status = 'CONFIRMED',
    payment_status = 'PAID',
    version = version + 1
WHERE id = :bookingId
  AND status = 'PENDING_PAYMENT'
  AND payment_status = 'PENDING_PAYMENT'
RETURNING id, booking_code, status
