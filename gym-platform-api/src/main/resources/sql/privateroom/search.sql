SELECT id,
       code,
       branch_id,
       room_id,
       name,
       capacity,
       hourly_price,
       currency,
       status,
       created_at,
       updated_at,
       count(*) OVER () AS total_count
FROM privateroom.private_room
WHERE branch_id = :branchId
  AND (:status IS NULL OR status = :status)
  AND (
      :keyword = ''
      OR code ILIKE '%' || :keyword || '%'
      OR name ILIKE '%' || :keyword || '%'
  )
ORDER BY code
LIMIT :size OFFSET :offset
