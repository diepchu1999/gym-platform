SELECT
    room.id,
    room.branch_id,
    branch.code AS branch_code,
    room.code,
    room.name,
    room.room_type,
    room.status,
    room.capacity
FROM branch.branch_room room
JOIN branch.branch_branch branch ON branch.id = room.branch_id
WHERE branch.code = :branchCode
  AND room.code = :roomCode
