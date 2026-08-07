SELECT
    session.id,
    session.code,
    session.class_type_id,
    type.code AS class_type_code,
    type.name AS class_type_name,
    session.branch_id,
    session.room_id,
    session.instructor_id,
    session.start_time,
    session.end_time,
    session.capacity,
    session.booked_count,
    session.status,
    session.created_at,
    session.updated_at,
    count(*) OVER() AS total_count
FROM groupclass.class_session session
JOIN groupclass.class_type type ON type.id = session.class_type_id
WHERE session.branch_id = :branchId
  AND (:classTypeCode IS NULL OR type.code = :classTypeCode)
  AND (:status IS NULL OR session.status = :status)
  AND (:fromTime IS NULL OR session.end_time > :fromTime)
  AND (:toTime IS NULL OR session.start_time < :toTime)
ORDER BY session.start_time, session.code
LIMIT :size OFFSET :offset
