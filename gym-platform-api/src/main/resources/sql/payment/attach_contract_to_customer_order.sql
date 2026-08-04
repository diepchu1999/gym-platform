UPDATE payment.customer_order
SET contract_id = :contractId
WHERE id = :orderId
  AND status = 'DRAFT'
  AND contract_id IS NULL
