UPDATE groupclass.class_session
SET status = 'ABORTED',
    booked_count = 0
WHERE code = :sessionCode
  AND status = 'ONGOING'
