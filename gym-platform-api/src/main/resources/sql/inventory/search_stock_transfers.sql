SELECT transfer.id,
       transfer.code,
       transfer.product_id,
       product.sku AS product_sku,
       product.name AS product_name,
       product.track_batch,
       transfer.from_branch_id,
       transfer.to_branch_id,
       transfer.quantity,
       transfer.status,
       transfer.created_by,
       transfer.created_at,
       transfer.dispatched_at,
       transfer.completed_at,
       transfer.cancelled_at,
       count(*) OVER () AS total_count
FROM inventory.stock_transfer transfer
JOIN inventory.product product ON product.id = transfer.product_id
WHERE (transfer.from_branch_id = :branchId OR transfer.to_branch_id = :branchId)
  AND (:productSku IS NULL OR product.sku = :productSku)
  AND (:status IS NULL OR transfer.status = :status)
ORDER BY transfer.created_at DESC, transfer.id DESC
LIMIT :size OFFSET :offset
