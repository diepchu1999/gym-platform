SELECT
    id,
    application_code,
    order_id,
    provider,
    status,
    provider_application_code,
    amount,
    submitted_at,
    approved_at,
    rejected_reason,
    created_at,
    updated_at
FROM finance.installment_application
WHERE application_code = :applicationCode
