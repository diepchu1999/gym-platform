INSERT INTO massage.massage_weekly_usage (
    member_id,
    week_start_date,
    total_free_count
)
VALUES (
    :memberId,
    :weekStart,
    :totalFreeCount
)
ON CONFLICT (member_id, week_start_date) DO UPDATE
SET total_free_count = GREATEST(
        massage.massage_weekly_usage.total_free_count,
        EXCLUDED.total_free_count
    )
RETURNING id,
          member_id,
          week_start_date,
          total_free_count,
          free_used_count
