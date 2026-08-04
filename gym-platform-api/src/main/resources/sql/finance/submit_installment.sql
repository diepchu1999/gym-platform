UPDATE finance.installment_application
SET status = 'SUBMITTED',
    submitted_at = :submittedAt
WHERE application_code = :applicationCode
  AND status = 'DRAFT'
  AND submitted_at IS NULL
