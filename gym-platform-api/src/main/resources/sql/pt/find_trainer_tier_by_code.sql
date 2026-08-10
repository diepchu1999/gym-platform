SELECT id,
       code,
       name,
       description,
       status,
       sort_order,
       created_at,
       updated_at
FROM pt.trainer_tier
WHERE code = :code
