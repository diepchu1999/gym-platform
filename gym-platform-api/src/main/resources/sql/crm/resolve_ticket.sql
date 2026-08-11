UPDATE crm.crm_ticket
SET status = 'RESOLVED',
    resolution = :resolution
WHERE ticket_code = :code
  AND status IN ('IN_PROGRESS', 'WAITING_CUSTOMER')
