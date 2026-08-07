UPDATE pt.trainer_tier
SET name = :name,
    description = :description,
    status = :status,
    sort_order = :sortOrder
WHERE id = :id
