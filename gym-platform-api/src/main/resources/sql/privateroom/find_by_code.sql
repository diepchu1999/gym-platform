SELECT id,
       code,
       branch_id,
       room_id,
       name,
       capacity,
       hourly_price,
       currency,
       status,
       created_at,
       updated_at
FROM privateroom.private_room
WHERE code = :code
