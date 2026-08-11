UPDATE crm.crm_care_task
SET status = 'IN_PROGRESS'
WHERE task_code = :code
  AND status = 'OPEN'
