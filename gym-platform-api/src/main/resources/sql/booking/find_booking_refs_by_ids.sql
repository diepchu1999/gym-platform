SELECT id, booking_code, status
FROM booking.booking
WHERE id IN (:bookingIds)
