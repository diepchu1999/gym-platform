SELECT batch.id,
       batch.batch_no,
       batch.expiry_date,
       batch.quantity
FROM inventory.product_batch batch
WHERE batch.product_id = :productId
  AND batch.branch_id = :branchId
  AND batch.quantity > 0
  AND (batch.expiry_date IS NULL OR batch.expiry_date >= :transactionDate)
ORDER BY batch.expiry_date ASC NULLS LAST, batch.id ASC
FOR UPDATE OF batch
