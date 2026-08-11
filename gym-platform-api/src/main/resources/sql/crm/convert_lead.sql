UPDATE crm.crm_lead
SET status = 'CONVERTED',
    converted_member_id = :memberId
WHERE code = :code
  AND status = 'TRIAL_REGISTERED'
  AND converted_member_id IS NULL
