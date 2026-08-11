UPDATE crm.crm_lead
SET status = 'VISITED'
WHERE code = :code
  AND status = 'INTERESTED'
