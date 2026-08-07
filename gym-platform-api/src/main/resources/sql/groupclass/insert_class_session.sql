INSERT INTO groupclass.class_session (
    class_type_id,
    branch_id,
    room_id,
    instructor_id,
    start_time,
    end_time,
    capacity
) VALUES (
    :classTypeId,
    :branchId,
    :roomId,
    :instructorId,
    :startTime,
    :endTime,
    :capacity
)
RETURNING id, code
