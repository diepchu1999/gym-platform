UPDATE groupclass.class_session
SET status = 'COMPLETED'
WHERE code = :sessionCode
  AND status = 'ONGOING'
