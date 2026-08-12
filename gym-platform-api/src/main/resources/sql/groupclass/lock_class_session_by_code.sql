SELECT session.id,
       session.code,
       session.class_type_id,
       class_type.code AS class_type_code,
       class_type.name AS class_type_name,
       session.branch_id,
       session.room_id,
       session.instructor_id,
       session.start_time,
       session.end_time,
       session.capacity,
       session.booked_count,
       session.status,
       session.created_at,
       session.updated_at
FROM groupclass.class_session session
JOIN groupclass.class_type class_type ON class_type.id = session.class_type_id
WHERE session.code = :code
FOR UPDATE OF session
