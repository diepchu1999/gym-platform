SELECT batch.id,
       batch.product_id,
       product.sku AS product_sku,
       product.name AS product_name,
       batch.branch_id,
       batch.batch_no,
       batch.expiry_date,
       batch.quantity,
       batch.created_at,
       batch.updated_at
FROM inventory.product_batch batch
JOIN inventory.product product ON product.id = batch.product_id
WHERE batch.product_id = :productId
  AND batch.branch_id = :branchId
  AND batch.batch_no = :batchNo
