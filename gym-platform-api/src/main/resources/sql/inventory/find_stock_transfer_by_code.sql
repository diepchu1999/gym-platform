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
       transfer.cancelled_at
FROM inventory.stock_transfer transfer
JOIN inventory.product product ON product.id = transfer.product_id
WHERE transfer.code = :code
