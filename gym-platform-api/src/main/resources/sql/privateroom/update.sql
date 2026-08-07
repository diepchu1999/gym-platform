UPDATE privateroom.private_room
SET name = :name,
    capacity = :capacity,
    hourly_price = :hourlyPrice,
    currency = :currency
WHERE id = :id
