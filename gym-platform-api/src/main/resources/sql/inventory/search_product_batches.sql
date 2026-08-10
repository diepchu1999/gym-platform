SELECT batch.id,
       batch.product_id,
       product.sku AS product_sku,
       product.name AS product_name,
       batch.branch_id,
       batch.batch_no,
       batch.expiry_date,
       batch.quantity,
       batch.created_at,
       batch.updated_at,
       count(*) OVER () AS total_count
FROM inventory.product_batch batch
JOIN inventory.product product ON product.id = batch.product_id
WHERE batch.branch_id = :branchId
  AND (:productSku IS NULL OR product.sku = :productSku)
  AND (
      :expired IS NULL
      OR (
          CASE
              WHEN batch.expiry_date IS NULL THEN false
              ELSE batch.expiry_date < :transactionDate
          END
      ) = :expired
  )
ORDER BY product.sku, batch.expiry_date ASC NULLS LAST, batch.id ASC
LIMIT :size OFFSET :offset
