SELECT ticket.id,
       ticket.ticket_code,
       ticket.equipment_id,
       asset.asset_code,
       asset.name AS asset_name,
       ticket.branch_id,
       ticket.reporter_type,
       ticket.reported_by,
       ticket.entered_by_staff_id,
       ticket.assigned_to,
       ticket.issue_description,
       ticket.image_url,
       ticket.status,
       ticket.priority,
       ticket.cost,
       ticket.resolution,
       ticket.resolved_at,
       ticket.created_at,
       ticket.updated_at,
       asset.status AS equipment_status,
       count(*) OVER () AS total_count
FROM equipment.maintenance_ticket ticket
JOIN equipment.equipment_asset asset ON asset.id = ticket.equipment_id
WHERE ticket.branch_id = :branchId
  AND (
      :keyword = ''
      OR ticket.ticket_code ILIKE '%' || :keyword || '%'
      OR asset.asset_code ILIKE '%' || :keyword || '%'
      OR asset.name ILIKE '%' || :keyword || '%'
      OR ticket.issue_description ILIKE '%' || :keyword || '%'
  )
  AND (:assetCode IS NULL OR asset.asset_code = :assetCode)
  AND (:status IS NULL OR ticket.status = :status)
  AND (:priority IS NULL OR ticket.priority = :priority)
ORDER BY ticket.created_at DESC, ticket.id DESC
LIMIT :size OFFSET :offset
