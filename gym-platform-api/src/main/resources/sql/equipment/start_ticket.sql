UPDATE equipment.maintenance_ticket
SET status = 'IN_PROGRESS'
WHERE ticket_code = :ticketCode
  AND status = 'ASSIGNED'
  AND assigned_to IS NOT NULL
