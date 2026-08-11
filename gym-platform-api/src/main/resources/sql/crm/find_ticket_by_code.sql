SELECT id,
       ticket_code,
       member_id,
       branch_id,
       category,
       priority,
       status,
       assigned_to,
       description,
       resolution,
       created_at,
       updated_at
FROM crm.crm_ticket
WHERE ticket_code = :code
