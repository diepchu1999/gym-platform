UPDATE equipment.maintenance_ticket
SET status = 'CLOSED'
WHERE ticket_code = :ticketCode
  AND status = 'RESOLVED'
  AND resolved_at IS NOT NULL
  AND resolution IS NOT NULL
