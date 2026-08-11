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
       task.updated_at,
       count(*) OVER () AS total_count
FROM crm.crm_care_task task
LEFT JOIN crm.crm_lead lead ON lead.id = task.lead_id
WHERE task.branch_id = :branchId
  AND (:memberId IS NULL OR task.member_id = :memberId)
  AND (:leadId IS NULL OR task.lead_id = :leadId)
  AND (:taskType IS NULL OR task.task_type = :taskType)
  AND (:status IS NULL OR task.status = :status)
  AND (:assignedTo IS NULL OR task.assigned_to = :assignedTo)
ORDER BY task.due_at, task.id
LIMIT :limit OFFSET :offset
