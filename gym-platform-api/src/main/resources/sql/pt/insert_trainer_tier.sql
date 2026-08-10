INSERT INTO pt.trainer_tier (name, description, sort_order)
VALUES (:name, :description, :sortOrder)
RETURNING id, code
