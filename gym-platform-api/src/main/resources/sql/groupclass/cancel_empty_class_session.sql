UPDATE groupclass.class_session
SET status = 'CANCELLED'
WHERE code = :sessionCode
  AND status IN ('SCHEDULED', 'OPEN_FOR_BOOKING', 'FULL')
  AND booked_count = 0
