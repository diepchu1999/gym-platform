SELECT
    id,
    booking_code,
    booking_type,
    branch_id,
    start_time,
    end_time,
    status,
    payment_status,
    count(*) OVER() AS total_count
FROM booking.booking
WHERE member_id = :memberId
ORDER BY start_time DESC, id DESC
LIMIT :size OFFSET :offset
