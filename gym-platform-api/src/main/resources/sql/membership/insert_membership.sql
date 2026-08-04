INSERT INTO membership.membership (
    member_id,
    package_plan_id,
    contract_id,
    sale_branch_id,
    status,
    effective_from,
    effective_to
) VALUES (
    :memberId,
    :packagePlanId,
    :contractId,
    :saleBranchId,
    :status,
    :effectiveFrom,
    :effectiveTo
)
RETURNING id, code
