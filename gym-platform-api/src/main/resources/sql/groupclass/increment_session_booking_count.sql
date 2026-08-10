UPDATE groupclass.class_session
SET booked_count = booked_count + 1,
    status = CASE
        WHEN booked_count + 1 = capacity THEN 'FULL'
        ELSE status
    END
WHERE id = :sessionId
  AND status = 'OPEN_FOR_BOOKING'
  AND booked_count < capacity
