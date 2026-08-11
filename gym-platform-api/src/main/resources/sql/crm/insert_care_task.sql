INSERT INTO crm.crm_care_task (
    branch_id,
    member_id,
    lead_id,
    task_type,
    assigned_to,
    due_at,
    note
) VALUES (
    :branchId,
    :memberId,
    :leadId,
    :taskType,
    :assignedTo,
    :dueAt,
    :note
)
RETURNING id, task_code AS code
