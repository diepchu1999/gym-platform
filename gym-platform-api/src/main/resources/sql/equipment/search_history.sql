SELECT asset.asset_code,
       ticket.ticket_code,
       history.action,
       history.note,
       history.cost,
       history.performed_by,
       history.performed_at,
       count(*) OVER () AS total_count
FROM equipment.maintenance_history history
JOIN equipment.equipment_asset asset ON asset.id = history.equipment_id
LEFT JOIN equipment.maintenance_ticket ticket ON ticket.id = history.ticket_id
WHERE asset.branch_id = :branchId
  AND (:assetCode IS NULL OR asset.asset_code = :assetCode)
  AND (:ticketCode IS NULL OR ticket.ticket_code = :ticketCode)
ORDER BY history.performed_at DESC, history.id DESC
LIMIT :size OFFSET :offset
