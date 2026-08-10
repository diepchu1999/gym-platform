SELECT id,
       code,
       name,
       internal_duration_minutes,
       price,
       currency,
       active,
       created_at,
       updated_at
FROM massage.massage_service
WHERE code = :code
