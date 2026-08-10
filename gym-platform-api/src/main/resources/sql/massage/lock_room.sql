SELECT status
FROM massage.massage_room
WHERE id = :id
FOR UPDATE
