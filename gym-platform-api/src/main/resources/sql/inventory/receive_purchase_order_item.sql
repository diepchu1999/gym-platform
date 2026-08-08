WITH stock_change AS (
    INSERT INTO inventory.inventory_stock(product_id, branch_id, quantity)
    VALUES (:productId, :branchId, :quantity)
    ON CONFLICT (product_id, branch_id) DO UPDATE
        SET quantity = inventory.inventory_stock.quantity + EXCLUDED.quantity,
            version = inventory.inventory_stock.version + 1,
            updated_at = now()
    RETURNING quantity
), movement AS (
    INSERT INTO inventory.stock_movement(
        product_id,
        branch_id,
        movement_type,
        quantity,
        reference_type,
        reference_id,
        created_by
    )
    SELECT :productId,
           :branchId,
           'IMPORT',
           :quantity,
           'PURCHASE_ORDER_ITEM',
           :purchaseOrderItemId,
           :receivedByStaffId
    FROM stock_change
    RETURNING id
)
SELECT stock_change.quantity AS quantity_after_receipt
FROM stock_change
CROSS JOIN movement
