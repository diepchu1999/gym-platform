UPDATE inventory.stock_transfer
SET status = 'COMPLETED',
    completed_at = now(),
    updated_at = now()
WHERE code = :code
  AND status = 'IN_TRANSIT'
