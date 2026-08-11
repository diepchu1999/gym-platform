UPDATE crm.crm_ticket
SET status = 'CLOSED'
WHERE ticket_code = :code
  AND status = 'RESOLVED'
