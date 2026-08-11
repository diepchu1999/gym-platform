UPDATE crm.crm_lead
SET status = 'LOST'
WHERE code = :code
  AND status IN ('NEW', 'CONTACTED', 'INTERESTED', 'VISITED', 'TRIAL_REGISTERED')
