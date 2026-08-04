INSERT INTO membership.membership (
    member_id,
    package_plan_id,
    contract_id,
    sale_branch_id,
    status,
    effective_from,
    effective_to
)
VALUES (
    :memberId,
    :packagePlanId,
    :contractId,
    :saleBranchId,
    :status,
    :effectiveFrom,
    :effectiveTo
)
ON CONFLICT (contract_id)
    WHERE contract_id IS NOT NULL
    DO NOTHING
RETURNING id, code
