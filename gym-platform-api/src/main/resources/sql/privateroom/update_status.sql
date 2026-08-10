UPDATE privateroom.private_room
SET status = :target
WHERE id = :id
  AND status = :expected
