UPDATE crm.crm_lead
SET status = 'CONTACTED'
WHERE code = :code
  AND status = 'NEW'
