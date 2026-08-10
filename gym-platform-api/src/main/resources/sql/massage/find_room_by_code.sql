SELECT id,
       code,
       branch_id,
       room_id,
       name,
       status,
       created_at,
       updated_at
FROM massage.massage_room
WHERE code = :code
