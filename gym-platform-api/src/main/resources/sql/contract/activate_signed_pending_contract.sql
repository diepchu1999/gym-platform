UPDATE contract.contract
SET status = 'ACTIVE',
    effective_from = :effectiveFrom,
    effective_to = :effectiveTo
WHERE contract_code = :contractCode
  AND status = 'PENDING_SIGNATURE'
  AND signed_at IS NOT NULL
  AND effective_from IS NULL
  AND effective_to IS NULL
