UPDATE finance.installment_application
SET status = 'PENDING_PROVIDER_APPROVAL'
WHERE application_code = :applicationCode
  AND status = 'SUBMITTED'
  AND submitted_at IS NOT NULL
