SELECT
    id,
    contract_code,
    member_id,
    package_plan_id,
    sale_branch_id,
    status,
    signed_at,
    effective_from,
    effective_to,
    total_amount,
    currency,
    document_url,
    created_at,
    updated_at
FROM contract.contract
WHERE contract_code = :contractCode
