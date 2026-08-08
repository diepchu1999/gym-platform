SELECT id,
       code,
       name,
       internal_duration_minutes,
       price,
       currency,
       active,
       created_at,
       updated_at,
       count(*) OVER () AS total_count
FROM massage.massage_service
WHERE (:active IS NULL OR active = :active)
  AND (
      :keyword = ''
      OR code ILIKE '%' || :keyword || '%'
      OR name ILIKE '%' || :keyword || '%'
  )
ORDER BY code
LIMIT :size OFFSET :offset
