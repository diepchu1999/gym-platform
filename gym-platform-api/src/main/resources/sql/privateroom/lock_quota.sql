SELECT id,
       member_id,
       year_month,
       total_minutes,
       used_minutes,
       reserved_minutes
FROM privateroom.private_room_quota
WHERE id = :quotaId
FOR UPDATE
