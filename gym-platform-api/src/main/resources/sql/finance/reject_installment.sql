UPDATE finance.installment_application
SET status = 'REJECTED',
    rejected_reason = :reason
WHERE application_code = :applicationCode
  AND status = 'PENDING_PROVIDER_APPROVAL'
