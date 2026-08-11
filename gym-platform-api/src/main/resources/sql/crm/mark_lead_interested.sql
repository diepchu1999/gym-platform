UPDATE crm.crm_lead
SET status = 'INTERESTED'
WHERE code = :code
  AND status = 'CONTACTED'
