SELECT adjustment.id,
       adjustment.code,
       adjustment.product_id,
       product.sku AS product_sku,
       product.name AS product_name,
       adjustment.branch_id,
       batch.batch_no,
       adjustment.quantity_delta,
       adjustment.reason,
       adjustment.created_by,
       adjustment.created_at,
       count(*) OVER () AS total_count
FROM inventory.stock_adjustment adjustment
JOIN inventory.product product ON product.id = adjustment.product_id
LEFT JOIN inventory.product_batch batch ON batch.id = adjustment.product_batch_id
WHERE adjustment.branch_id = :branchId
  AND (:productSku IS NULL OR product.sku = :productSku)
ORDER BY adjustment.created_at DESC, adjustment.id DESC
LIMIT :size OFFSET :offset
