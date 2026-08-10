SELECT product.sku AS product_sku,
       product.name AS product_name,
       movement.branch_id,
       movement.movement_type,
       movement.quantity,
       movement.reference_type,
       COALESCE(movement.reference_code, CASE
           WHEN movement.reference_type = 'PURCHASE_ORDER_ITEM'
               THEN purchase_order.po_code
           WHEN movement.reference_type = 'STOCK_TRANSFER'
               THEN stock_transfer.code
           WHEN movement.reference_type = 'STOCK_ADJUSTMENT'
               THEN stock_adjustment.code
           ELSE NULL
       END) AS reference_code,
       movement.created_by,
       movement.created_at,
       count(*) OVER () AS total_count
FROM inventory.stock_movement movement
JOIN inventory.product product ON product.id = movement.product_id
LEFT JOIN inventory.purchase_order_item purchase_order_item
       ON movement.reference_type = 'PURCHASE_ORDER_ITEM'
      AND purchase_order_item.id = movement.reference_id
LEFT JOIN inventory.purchase_order purchase_order
       ON purchase_order.id = purchase_order_item.purchase_order_id
LEFT JOIN inventory.stock_transfer stock_transfer
       ON movement.reference_type = 'STOCK_TRANSFER'
      AND stock_transfer.id = movement.reference_id
LEFT JOIN inventory.stock_adjustment stock_adjustment
       ON movement.reference_type = 'STOCK_ADJUSTMENT'
      AND stock_adjustment.id = movement.reference_id
WHERE movement.branch_id = :branchId
  AND (:productSku IS NULL OR product.sku = :productSku)
  AND (:movementType IS NULL OR movement.movement_type = :movementType)
ORDER BY movement.created_at DESC, movement.id DESC
LIMIT :size OFFSET :offset
