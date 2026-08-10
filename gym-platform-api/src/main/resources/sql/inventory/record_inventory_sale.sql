WITH stock_change AS (
    UPDATE inventory.inventory_stock
    SET quantity = quantity - :quantity,
        version = version + 1,
        updated_at = now()
    WHERE product_id = :productId
      AND branch_id = :branchId
      AND quantity >= :quantity
    RETURNING quantity
), movement AS (
    INSERT INTO inventory.stock_movement(
        product_id,
        branch_id,
        movement_type,
        quantity,
        reference_type,
        reference_id,
        reference_code,
        created_by
    )
    SELECT :productId,
           :branchId,
           'SALE',
           -:quantity,
           'CUSTOMER_ORDER_ITEM',
           :orderItemId,
           :orderCode,
           :soldByStaffId
    FROM stock_change
    RETURNING id
)
SELECT stock_change.quantity AS quantity_after
FROM stock_change
CROSS JOIN movement
