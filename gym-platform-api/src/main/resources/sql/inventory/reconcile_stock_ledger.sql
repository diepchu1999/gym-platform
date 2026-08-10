WITH ledger AS (
    SELECT product_id,
           branch_id,
           SUM(quantity) AS ledger_quantity
    FROM inventory.stock_movement
    GROUP BY product_id, branch_id
), batches AS (
    SELECT product_id,
           branch_id,
           SUM(quantity) AS batch_quantity
    FROM inventory.product_batch
    GROUP BY product_id, branch_id
)
SELECT COALESCE(stock.product_id, ledger.product_id, batches.product_id) AS product_id,
       COALESCE(stock.branch_id, ledger.branch_id, batches.branch_id) AS branch_id,
       product.sku,
       product.track_batch,
       COALESCE(stock.quantity, 0) AS stock_quantity,
       COALESCE(ledger.ledger_quantity, 0) AS ledger_quantity,
       COALESCE(batches.batch_quantity, 0) AS batch_quantity
FROM inventory.inventory_stock stock
FULL JOIN ledger USING (product_id, branch_id)
FULL JOIN batches
       ON batches.product_id = COALESCE(stock.product_id, ledger.product_id)
      AND batches.branch_id = COALESCE(stock.branch_id, ledger.branch_id)
JOIN inventory.product product
  ON product.id = COALESCE(stock.product_id, ledger.product_id, batches.product_id)
WHERE COALESCE(stock.quantity, 0) <> COALESCE(ledger.ledger_quantity, 0)
   OR (product.track_batch
       AND COALESCE(stock.quantity, 0) <> COALESCE(batches.batch_quantity, 0))
   OR (NOT product.track_batch AND COALESCE(batches.batch_quantity, 0) <> 0)
ORDER BY product_id, branch_id
