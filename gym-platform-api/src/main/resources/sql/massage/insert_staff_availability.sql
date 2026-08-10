INSERT INTO massage.massage_staff_availability (
    staff_id,
    branch_id,
    day_of_week,
    start_time,
    end_time
)
VALUES (
    :staffId,
    :branchId,
    :dayOfWeek,
    :startTime,
    :endTime
)
