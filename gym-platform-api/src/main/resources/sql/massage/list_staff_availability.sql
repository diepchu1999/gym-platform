SELECT id,
       staff_id,
       branch_id,
       day_of_week,
       start_time,
       end_time
FROM massage.massage_staff_availability
WHERE staff_id = :staffId
  AND branch_id = :branchId
ORDER BY day_of_week, start_time, end_time
