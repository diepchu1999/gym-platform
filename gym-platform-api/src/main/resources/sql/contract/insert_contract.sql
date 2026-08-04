INSERT INTO contract.contract (
    member_id,
    package_plan_id,
    sale_branch_id,
    status,
    signed_at,
    effective_from,
    effective_to,
    total_amount,
    currency,
    document_url
)
VALUES (
    :memberId,
    :packagePlanId,
    :saleBranchId,
    'DRAFT',
    NULL,
    NULL,
    NULL,
    :totalAmount,
    :currency,
    NULL
)
RETURNING id, contract_code
