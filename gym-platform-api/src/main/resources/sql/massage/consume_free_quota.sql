UPDATE massage.massage_weekly_usage
SET free_used_count = free_used_count + 1
WHERE id = :id
  AND free_used_count < total_free_count
