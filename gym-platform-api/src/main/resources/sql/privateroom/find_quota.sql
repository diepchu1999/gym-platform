SELECT total_minutes, used_minutes, reserved_minutes
FROM privateroom.private_room_quota
WHERE member_id = :memberId
  AND year_month = :month
