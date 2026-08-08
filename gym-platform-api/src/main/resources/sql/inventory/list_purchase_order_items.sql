SELECT item.id,
       item.purchase_order_id,
       item.product_id,
       product.sku AS product_sku,
       product.name AS product_name,
       product.track_batch,
       item.quantity,
       item.unit_cost,
       item.line_amount
FROM inventory.purchase_order_item item
JOIN inventory.product product ON product.id = item.product_id
WHERE item.purchase_order_id = :purchaseOrderId
ORDER BY item.id
