UPDATE crm.crm_ticket
SET status = 'ASSIGNED',
    assigned_to = :assigneeStaffId
WHERE ticket_code = :code
  AND status = 'NEW'
  AND assigned_to IS NULL
