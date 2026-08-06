WITH candidates AS (
    SELECT booking_row.id
    FROM booking.booking booking_row
    JOIN booking.booking_hold hold_row ON hold_row.booking_id = booking_row.id
    WHERE booking_row.status = 'PENDING_PAYMENT'
      AND hold_row.status = 'HELD'
      AND hold_row.expires_at <= :expiredAt
    ORDER BY hold_row.expires_at, booking_row.id
    LIMIT :batchSize
    FOR UPDATE OF booking_row, hold_row SKIP LOCKED
), expired AS (
    UPDATE booking.booking booking_row
    SET status = 'EXPIRED',
        version = version + 1
    FROM candidates
    WHERE booking_row.id = candidates.id
      AND booking_row.status = 'PENDING_PAYMENT'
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
), released_holds AS (
    UPDATE booking.booking_hold hold_row
    SET status = 'RELEASED'
    FROM expired
    WHERE hold_row.booking_id = expired.id
      AND hold_row.status = 'HELD'
      AND hold_row.expires_at <= :expiredAt
    RETURNING hold_row.booking_id
), released_slots AS (
    UPDATE booking.booking_resource_slot slot
    SET released_at = :expiredAt
    FROM expired
    WHERE slot.booking_id = expired.id
      AND slot.released_at IS NULL
    RETURNING slot.booking_id
)
SELECT expired.*,
       (SELECT count(*) FROM released_holds WHERE booking_id = expired.id) AS released_hold_count,
       (SELECT count(*) FROM released_slots WHERE booking_id = expired.id) AS released_slot_count
FROM expired
ORDER BY expired.id
