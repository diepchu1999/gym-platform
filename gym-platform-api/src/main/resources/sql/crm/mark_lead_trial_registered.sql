UPDATE crm.crm_lead
SET status = 'TRIAL_REGISTERED'
WHERE code = :code
  AND status = 'VISITED'
