INSERT INTO pt.trainer_availability (
    trainer_id,
    branch_id,
    day_of_week,
    start_time,
    end_time
)
VALUES (
    :trainerId,
    :branchId,
    :dayOfWeek,
    :startTime,
    :endTime
)
