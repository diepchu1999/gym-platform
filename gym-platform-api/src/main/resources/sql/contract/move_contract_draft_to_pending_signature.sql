UPDATE contract.contract
SET status = 'PENDING_SIGNATURE'
WHERE contract_code = :contractCode
  AND status = 'DRAFT'
