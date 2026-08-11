UPDATE crm.crm_ticket
SET status = 'WAITING_CUSTOMER'
WHERE ticket_code = :code
  AND status = 'IN_PROGRESS'
