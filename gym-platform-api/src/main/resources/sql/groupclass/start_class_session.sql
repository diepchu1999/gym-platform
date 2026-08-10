UPDATE groupclass.class_session
SET status = 'ONGOING'
WHERE code = :sessionCode
  AND status IN ('OPEN_FOR_BOOKING', 'FULL')
