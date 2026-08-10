WITH claimed AS (
    UPDATE privateroom.private_room_booking
    SET quota_restored_at = :restoredAt
    WHERE booking_id = :bookingId
      AND private_room_quota_id IS NOT NULL
      AND quota_minutes > 0
      AND quota_restored_at IS NULL
    RETURNING private_room_quota_id, quota_minutes
), updated AS (
    UPDATE privateroom.private_room_quota quota
    SET used_minutes = quota.used_minutes - claimed.quota_minutes
    FROM claimed
    WHERE quota.id = claimed.private_room_quota_id
      AND quota.used_minutes >= claimed.quota_minutes
    RETURNING quota.id
)
SELECT (SELECT count(*) FROM claimed)::int AS claimed_rows,
       (SELECT count(*) FROM updated)::int AS updated_quotas
