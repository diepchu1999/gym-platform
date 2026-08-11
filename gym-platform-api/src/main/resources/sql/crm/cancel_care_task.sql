UPDATE crm.crm_care_task
SET status = 'CANCELLED'
WHERE task_code = :code
  AND status IN ('OPEN', 'IN_PROGRESS')
