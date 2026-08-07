WITH released AS (
    UPDATE privateroom.private_room_quota_reservation
    SET status = 'RELEASED',
        released_at = :releasedAt
    WHERE booking_id = :bookingId
      AND status = 'HELD'
    RETURNING quota_id, reserved_minutes
), updated AS (
    UPDATE privateroom.private_room_quota quota
    SET reserved_minutes = quota.reserved_minutes - released.reserved_minutes
    FROM released
    WHERE quota.id = released.quota_id
      AND quota.reserved_minutes >= released.reserved_minutes
    RETURNING quota.id
)
SELECT (SELECT count(*) FROM released)::int AS claimed_rows,
       (SELECT count(*) FROM updated)::int AS updated_quotas
