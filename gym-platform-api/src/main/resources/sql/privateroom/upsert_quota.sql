INSERT INTO privateroom.private_room_quota (
    member_id,
    year_month,
    total_minutes
)
VALUES (
    :memberId,
    :yearMonth,
    :totalMinutes
)
ON CONFLICT (member_id, year_month) DO UPDATE
SET total_minutes = GREATEST(
        privateroom.private_room_quota.total_minutes,
        EXCLUDED.total_minutes
    )
RETURNING id,
          member_id,
          year_month,
          total_minutes,
          used_minutes,
          reserved_minutes
