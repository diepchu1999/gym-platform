WITH released AS (
    UPDATE privateroom.private_room_quota_reservation
    SET status = 'RELEASED',
        released_at = :releasedAt
    WHERE quota_id = :quotaId
      AND status = 'HELD'
      AND expires_at <= :releasedAt
    RETURNING quota_id, reserved_minutes
), totals AS (
    SELECT quota_id,
           count(*)::int AS reservation_count,
           sum(reserved_minutes)::int AS released_minutes
    FROM released
    GROUP BY quota_id
), updated AS (
    UPDATE privateroom.private_room_quota quota
    SET reserved_minutes = quota.reserved_minutes - totals.released_minutes
    FROM totals
    WHERE quota.id = totals.quota_id
      AND quota.reserved_minutes >= totals.released_minutes
    RETURNING quota.id
)
SELECT COALESCE((SELECT sum(reservation_count) FROM totals), 0)::int
           AS released_reservations,
       COALESCE((SELECT sum(released_minutes) FROM totals), 0)::int
           AS released_minutes,
       (SELECT count(*) FROM totals)::int AS affected_quotas,
       (SELECT count(*) FROM updated)::int AS updated_quotas
