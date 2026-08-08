UPDATE massage.massage_service
SET name = :name,
    internal_duration_minutes = :durationMinutes,
    price = :price,
    currency = :currency,
    active = :active
WHERE id = :id
