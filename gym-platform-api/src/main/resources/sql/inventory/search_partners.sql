SELECT id,
       code,
       name,
       type,
       contact,
       active,
       created_at,
       updated_at,
       count(*) OVER () AS total_count
FROM inventory.product_partner
WHERE (:keyword = ''
       OR code ILIKE '%' || :keyword || '%'
       OR name ILIKE '%' || :keyword || '%')
  AND (:type IS NULL OR type = :type)
  AND (:active IS NULL OR active = :active)
ORDER BY code
LIMIT :size OFFSET :offset
