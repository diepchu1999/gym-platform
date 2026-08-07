UPDATE groupclass.class_session
SET status = 'OPEN_FOR_BOOKING'
WHERE code = :sessionCode
  AND status = 'SCHEDULED'
