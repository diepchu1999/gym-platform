UPDATE massage.massage_room
SET status = :target
WHERE id = :id
  AND status = :expected
