UPDATE finance.installment_application
SET status = 'APPROVED',
    provider_application_code = :providerApplicationCode,
    approved_at = :approvedAt,
    rejected_reason = NULL
WHERE application_code = :applicationCode
  AND status = 'PENDING_PROVIDER_APPROVAL'
  AND approved_at IS NULL
