WITH claimed AS (
    UPDATE massage.massage_booking
    SET free_quota_restored_at = :restoredAt
    WHERE booking_id = :bookingId
      AND free_quota_used
      AND num_nonnulls(weekly_usage_id, recovery_credit_id) = 1
      AND free_quota_restored_at IS NULL
    RETURNING booking_id, weekly_usage_id, recovery_credit_id
), updated_usage AS (
    UPDATE massage.massage_weekly_usage usage
    SET free_used_count = usage.free_used_count - 1
    FROM claimed
    WHERE usage.id = claimed.weekly_usage_id
      AND usage.free_used_count > 0
    RETURNING usage.id
), restored_credit AS (
    UPDATE massage.massage_recovery_credit credit
    SET consumed_by_booking_id = NULL,
        consumed_at = NULL
    FROM claimed
    WHERE credit.id = claimed.recovery_credit_id
      AND credit.consumed_by_booking_id = claimed.booking_id
      AND credit.consumed_at IS NOT NULL
    RETURNING credit.id
)
SELECT (SELECT count(*) FROM claimed)::int AS claimed_rows,
       (
           (SELECT count(*) FROM updated_usage)
           + (SELECT count(*) FROM restored_credit)
       )::int AS updated_usages
