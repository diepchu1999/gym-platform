UPDATE finance.installment_application
SET status = 'DISBURSED'
WHERE application_code = :applicationCode
  AND status = 'APPROVED'
  AND provider_application_code IS NOT NULL
  AND approved_at IS NOT NULL
