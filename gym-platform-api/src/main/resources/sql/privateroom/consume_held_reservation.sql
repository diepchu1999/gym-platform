WITH consumed AS (
    UPDATE privateroom.private_room_quota_reservation
    SET status = 'CONSUMED',
        consumed_at = :consumedAt
    WHERE booking_id = :bookingId
      AND status = 'HELD'
      AND expires_at > :consumedAt
    RETURNING quota_id, reserved_minutes
), updated AS (
    UPDATE privateroom.private_room_quota quota
    SET reserved_minutes = quota.reserved_minutes - consumed.reserved_minutes,
        used_minutes = quota.used_minutes + consumed.reserved_minutes
    FROM consumed
    WHERE quota.id = consumed.quota_id
      AND quota.reserved_minutes >= consumed.reserved_minutes
    RETURNING quota.id
)
SELECT (SELECT count(*) FROM consumed)::int AS claimed_rows,
       (SELECT count(*) FROM updated)::int AS updated_quotas
