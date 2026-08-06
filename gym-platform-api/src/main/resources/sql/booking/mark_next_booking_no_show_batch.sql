WITH candidates AS (
    SELECT booking_row.id, booking_row.status
    FROM booking.booking booking_row
    WHERE booking_row.status IN ('CONFIRMED', 'WAITING_CUSTOMER_CONFIRMATION')
      AND COALESCE(
              booking_row.customer_confirmation_deadline,
              booking_row.start_time + make_interval(secs => :lateArrivalSeconds)
          ) <= :noShowAt
    ORDER BY booking_row.start_time, booking_row.id
    LIMIT :batchSize
    FOR UPDATE OF booking_row SKIP LOCKED
), marked AS (
    UPDATE booking.booking booking_row
    SET status = 'NO_SHOW',
        no_show_at = :noShowAt,
        customer_confirmation_deadline = COALESCE(
            booking_row.customer_confirmation_deadline,
            booking_row.start_time + make_interval(secs => :lateArrivalSeconds)
        ),
        version = version + 1
    FROM candidates
    WHERE booking_row.id = candidates.id
      AND booking_row.status = candidates.status
    RETURNING booking_row.id,
              booking_row.booking_code,
              booking_row.booking_type,
              booking_row.member_id,
              booking_row.branch_id,
              booking_row.status,
              booking_row.payment_status,
              booking_row.used_quota_type,
              booking_row.used_quota_amount,
              booking_row.start_time,
              booking_row.end_time
), released_slots AS (
    UPDATE booking.booking_resource_slot slot
    SET released_at = :noShowAt
    FROM marked
    WHERE slot.booking_id = marked.id
      AND slot.released_at IS NULL
    RETURNING slot.booking_id
)
SELECT marked.*,
       (SELECT count(*) FROM released_slots WHERE booking_id = marked.id) AS released_slot_count
FROM marked
ORDER BY marked.id
