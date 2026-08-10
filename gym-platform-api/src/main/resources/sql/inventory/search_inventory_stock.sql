SELECT product.sku AS product_sku,
       product.name AS product_name,
       product.product_type,
       stock.branch_id,
       stock.quantity,
       stock.low_stock_threshold,
       product.track_batch,
       product.active AS product_active,
       stock.updated_at,
       count(*) OVER () AS total_count
FROM inventory.inventory_stock stock
JOIN inventory.product product ON product.id = stock.product_id
WHERE stock.branch_id = :branchId
  AND (:keyword = ''
       OR product.sku ILIKE '%' || :keyword || '%'
       OR product.name ILIKE '%' || :keyword || '%')
  AND (:productType IS NULL OR product.product_type = :productType)
  AND (:lowStock IS NULL OR (stock.quantity <= stock.low_stock_threshold) = :lowStock)
ORDER BY product.sku
LIMIT :size OFFSET :offset
