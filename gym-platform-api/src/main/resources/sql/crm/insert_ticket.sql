INSERT INTO crm.crm_ticket (
    member_id,
    branch_id,
    category,
    priority,
    description
) VALUES (
    :memberId,
    :branchId,
    :category,
    :priority,
    :description
)
RETURNING id, ticket_code AS code
