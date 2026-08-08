INSERT INTO massage.massage_service (
    name,
    internal_duration_minutes,
    price,
    currency
)
VALUES (
    :name,
    :durationMinutes,
    :price,
    :currency
)
RETURNING id, code
