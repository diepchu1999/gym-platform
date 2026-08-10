SELECT status
FROM privateroom.private_room
WHERE id = :id
FOR UPDATE
