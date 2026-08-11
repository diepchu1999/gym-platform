SELECT id,
       code,
       branch_id,
       full_name,
       phone,
       email,
       source,
       interested_service,
       status,
       assigned_to,
       next_follow_up_at,
       converted_member_id,
       created_at,
       updated_at
FROM crm.crm_lead
WHERE code = :code
