UPDATE groupclass.class_session
SET booked_count = booked_count - 1,
    status = CASE
        WHEN status = 'FULL' THEN 'OPEN_FOR_BOOKING'
        ELSE status
    END
WHERE id = :sessionId
  AND booked_count > 0
