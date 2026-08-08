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
       asset.status AS equipment_status
FROM equipment.maintenance_ticket ticket
JOIN equipment.equipment_asset asset ON asset.id = ticket.equipment_id
WHERE ticket.ticket_code = :ticketCode
