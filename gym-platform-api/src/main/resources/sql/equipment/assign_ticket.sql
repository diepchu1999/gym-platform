UPDATE equipment.maintenance_ticket
SET assigned_to = :assigneeStaffId,
    status = 'ASSIGNED'
WHERE ticket_code = :ticketCode
  AND status = 'NEW'
