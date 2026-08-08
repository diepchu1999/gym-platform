WITH positive_stock AS (
    INSERT INTO inventory.inventory_stock(product_id, branch_id, quantity)
    SELECT :productId, :branchId, :quantityDelta
    WHERE :quantityDelta > 0
    ON CONFLICT (product_id, branch_id) DO UPDATE
        SET quantity = inventory.inventory_stock.quantity + EXCLUDED.quantity,
            version = inventory.inventory_stock.version + 1,
            updated_at = now()
    RETURNING quantity
), negative_stock AS (
    UPDATE inventory.inventory_stock
    SET quantity = quantity + :quantityDelta,
        version = version + 1,
        updated_at = now()
    WHERE product_id = :productId
      AND branch_id = :branchId
      AND :quantityDelta < 0
      AND quantity + :quantityDelta >= 0
    RETURNING quantity
), stock_change AS (
    SELECT quantity FROM positive_stock
    UNION ALL
    SELECT quantity FROM negative_stock
), adjustment AS (
    INSERT INTO inventory.stock_adjustment(
        product_id,
        branch_id,
        product_batch_id,
        quantity_delta,
        reason,
        created_by
    )
    SELECT :productId,
           :branchId,
           :productBatchId,
           :quantityDelta,
           :reason,
           :createdBy
    FROM stock_change
    RETURNING id, code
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
           'ADJUSTMENT',
           :quantityDelta,
           'STOCK_ADJUSTMENT',
           adjustment.id,
           :createdBy
    FROM adjustment
    RETURNING id
)
SELECT adjustment.id,
       adjustment.code,
       stock_change.quantity AS quantity_after
FROM adjustment
CROSS JOIN stock_change
CROSS JOIN movement
