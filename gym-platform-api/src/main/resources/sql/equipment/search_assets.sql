SELECT id,
       asset_code,
       name,
       category,
       branch_id,
       room_id,
       area,
       status,
       purchase_date,
       supplier,
       next_maintenance_date,
       qr_code,
       created_at,
       updated_at,
       count(*) OVER () AS total_count
FROM equipment.equipment_asset
WHERE branch_id = :branchId
  AND (
      :keyword = ''
      OR asset_code ILIKE '%' || :keyword || '%'
      OR name ILIKE '%' || :keyword || '%'
      OR coalesce(qr_code, '') ILIKE '%' || :keyword || '%'
  )
  AND (:category IS NULL OR category = :category)
  AND (:status IS NULL OR status = :status)
  AND (:roomId IS NULL OR room_id = :roomId)
ORDER BY created_at DESC, id DESC
LIMIT :size OFFSET :offset
