UPDATE equipment.maintenance_ticket
SET status = 'RESOLVED',
    resolution = :resolution,
    cost = :cost,
    resolved_at = :resolvedAt
WHERE ticket_code = :ticketCode
  AND status = 'WAITING_CUSTOMER'
