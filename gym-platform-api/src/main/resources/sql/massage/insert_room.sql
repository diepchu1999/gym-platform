INSERT INTO massage.massage_room (
    branch_id,
    room_id,
    name
)
VALUES (
    :branchId,
    :branchRoomId,
    :name
)
RETURNING id, code
