SELECT id,
       code,
       name,
       description,
       status,
       sort_order,
       created_at,
       updated_at,
       count(*) OVER () AS total_count
FROM pt.trainer_tier
WHERE (:status IS NULL OR status = :status)
  AND (
      :keyword = ''
      OR code ILIKE '%' || :keyword || '%'
      OR name ILIKE '%' || :keyword || '%'
  )
ORDER BY sort_order, name, code
LIMIT :size OFFSET :offset
