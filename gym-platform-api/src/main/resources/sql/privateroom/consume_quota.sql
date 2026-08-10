UPDATE privateroom.private_room_quota
SET used_minutes = used_minutes + :minutes
WHERE id = :quotaId
  AND :minutes > 0
  AND used_minutes + reserved_minutes + :minutes <= total_minutes
