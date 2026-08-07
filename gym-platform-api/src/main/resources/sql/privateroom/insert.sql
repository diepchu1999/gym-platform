INSERT INTO privateroom.private_room (
    branch_id,
    room_id,
    name,
    capacity,
    hourly_price,
    currency
)
VALUES (
    :branchId,
    :branchRoomId,
    :name,
    :capacity,
    :hourlyPrice,
    :currency
)
RETURNING id, code
