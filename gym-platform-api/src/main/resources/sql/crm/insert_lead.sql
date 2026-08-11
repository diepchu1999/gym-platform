INSERT INTO crm.crm_lead (
    branch_id,
    full_name,
    phone,
    email,
    source,
    interested_branch_id,
    interested_service,
    assigned_to,
    next_follow_up_at
) VALUES (
    :branchId,
    :fullName,
    :phone,
    :email,
    :source,
    :branchId,
    :interestedService,
    :assignedTo,
    :nextFollowUpAt
)
RETURNING id, code
