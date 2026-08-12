SELECT
    id,
    booking_code,
    booking_type,
    branch_id,
    start_time,
    end_time,
    status,
    payment_status
FROM booking.booking
WHERE booking_code = :bookingCode
  AND member_id = :memberId
