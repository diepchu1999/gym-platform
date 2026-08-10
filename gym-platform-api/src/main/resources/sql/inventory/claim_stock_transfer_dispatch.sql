UPDATE inventory.stock_transfer
SET status = 'IN_TRANSIT',
    dispatched_at = now(),
    updated_at = now()
WHERE code = :code
  AND status = 'DRAFT'
