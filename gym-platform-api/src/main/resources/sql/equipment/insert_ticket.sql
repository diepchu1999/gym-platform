INSERT INTO equipment.maintenance_ticket (
    equipment_id,
    branch_id,
    reporter_type,
    reported_by,
    entered_by_staff_id,
    issue_description,
    image_url,
    priority
)
VALUES (
    :equipmentId,
    :branchId,
    :reporterType,
    :reportedBy,
    :enteredByStaffId,
    :issueDescription,
    :imageKey,
    :priority
)
RETURNING id, ticket_code
