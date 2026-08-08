SELECT CASE
           WHEN :trackBatch THEN COALESCE((
               SELECT SUM(batch.quantity)
               FROM inventory.product_batch batch
               WHERE batch.product_id = :productId
                 AND batch.branch_id = :branchId
                 AND batch.quantity > 0
                 AND (batch.expiry_date IS NULL OR batch.expiry_date >= :transactionDate)
           ), 0)
           ELSE stock.quantity
       END AS saleable_quantity
FROM inventory.inventory_stock stock
WHERE stock.product_id = :productId
  AND stock.branch_id = :branchId
