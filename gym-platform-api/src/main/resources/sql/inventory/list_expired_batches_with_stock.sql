SELECT product.sku AS product_sku,
       product.name AS product_name,
       batch.branch_id,
       batch.batch_no,
       batch.expiry_date,
       batch.quantity
FROM inventory.product_batch batch
JOIN inventory.product product ON product.id = batch.product_id
WHERE batch.quantity > 0
  AND batch.expiry_date < (CURRENT_TIMESTAMP AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
ORDER BY batch.branch_id, batch.expiry_date, product.sku, batch.id
