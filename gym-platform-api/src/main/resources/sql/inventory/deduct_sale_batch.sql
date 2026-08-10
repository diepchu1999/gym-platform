UPDATE inventory.product_batch
SET quantity = quantity - :quantity,
    updated_at = now()
WHERE id = :batchId
  AND quantity >= :quantity
RETURNING id, quantity
