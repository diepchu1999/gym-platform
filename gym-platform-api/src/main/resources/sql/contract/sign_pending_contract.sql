UPDATE contract.contract
SET signed_at = :signedAt
WHERE contract_code = :contractCode
  AND status = 'PENDING_SIGNATURE'
  AND signed_at IS NULL
