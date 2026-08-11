UPDATE crm.crm_ticket
SET status = 'IN_PROGRESS'
WHERE ticket_code = :code
  AND status = 'WAITING_CUSTOMER'
