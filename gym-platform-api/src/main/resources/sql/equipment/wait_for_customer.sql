UPDATE equipment.maintenance_ticket
SET status = 'WAITING_CUSTOMER'
WHERE ticket_code = :ticketCode
  AND status = 'IN_PROGRESS'
