WITH candidates AS MATERIALIZED (
    SELECT reservation.id
    FROM privateroom.private_room_quota_reservation reservation
    WHERE reservation.status = 'HELD'
      AND reservation.expires_at <= :releasedAt
    ORDER BY reservation.expires_at, reservation.id
    LIMIT :batchSize
    FOR UPDATE SKIP LOCKED
), released AS (
    UPDATE privateroom.private_room_quota_reservation reservation
    SET status = 'RELEASED',
        released_at = :releasedAt
    FROM candidates
    WHERE reservation.id = candidates.id
      AND reservation.status = 'HELD'
    RETURNING reservation.quota_id, reservation.reserved_minutes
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
