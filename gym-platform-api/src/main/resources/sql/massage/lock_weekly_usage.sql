SELECT id,
       member_id,
       week_start_date,
       total_free_count,
       free_used_count
FROM massage.massage_weekly_usage
WHERE id = :id
FOR UPDATE
