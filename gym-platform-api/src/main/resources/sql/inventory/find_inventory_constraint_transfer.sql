SELECT transfer.code,
       product.sku AS product_sku,
       transfer.from_branch_id,
       transfer.to_branch_id
FROM inventory.stock_transfer transfer
JOIN inventory.product product ON product.id = transfer.product_id
WHERE transfer.id = :transferId
