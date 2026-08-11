UPDATE crm.crm_care_task
SET status = 'DONE',
    result = :result
WHERE task_code = :code
  AND status = 'IN_PROGRESS'
