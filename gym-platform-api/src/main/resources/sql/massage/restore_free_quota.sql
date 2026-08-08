WITH claimed AS (
    UPDATE massage.massage_booking
    SET free_quota_restored_at = :restoredAt
    WHERE booking_id = :bookingId
      AND free_quota_used
      AND weekly_usage_id IS NOT NULL
      AND free_quota_restored_at IS NULL
    RETURNING weekly_usage_id
), updated AS (
    UPDATE massage.massage_weekly_usage usage
    SET free_used_count = usage.free_used_count - 1
    FROM claimed
    WHERE usage.id = claimed.weekly_usage_id
      AND usage.free_used_count > 0
    RETURNING usage.id
)
SELECT (SELECT count(*) FROM claimed)::int AS claimed_rows,
       (SELECT count(*) FROM updated)::int AS updated_usages
