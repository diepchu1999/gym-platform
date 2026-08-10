SELECT id,
       trainer_id,
       branch_id,
       day_of_week,
       start_time,
       end_time
FROM pt.trainer_availability
WHERE trainer_id = :trainerId
ORDER BY day_of_week, start_time, end_time
