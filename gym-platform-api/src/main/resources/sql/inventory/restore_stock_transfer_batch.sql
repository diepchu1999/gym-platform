UPDATE inventory.product_batch
SET quantity = quantity + :quantity,
    updated_at = now()
WHERE id = :sourceBatchId
RETURNING id, quantity
