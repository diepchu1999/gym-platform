SELECT task.id,
       task.task_code,
       task.branch_id,
       task.member_id,
       task.lead_id,
       lead.code AS lead_code,
       task.task_type,
       task.assigned_to,
       task.related_booking_code,
       task.due_at,
       task.status,
       task.result,
       task.note,
       task.created_at,
       task.updated_at
FROM crm.crm_care_task task
LEFT JOIN crm.crm_lead lead ON lead.id = task.lead_id
WHERE task.task_code = :code
