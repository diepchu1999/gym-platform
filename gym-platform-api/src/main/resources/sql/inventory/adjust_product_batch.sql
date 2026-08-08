WITH positive_change AS (
    INSERT INTO inventory.product_batch(
        product_id,
        branch_id,
        batch_no,
        expiry_date,
        quantity
    )
    SELECT :productId,
           :branchId,
           :batchNo,
           :expiryDate,
           :quantityDelta
    WHERE :quantityDelta > 0
    ON CONFLICT (product_id, branch_id, batch_no) DO UPDATE
        SET quantity = inventory.product_batch.quantity + EXCLUDED.quantity,
            updated_at = now()
        WHERE inventory.product_batch.expiry_date IS NOT DISTINCT FROM EXCLUDED.expiry_date
    RETURNING id, quantity
), negative_change AS (
    UPDATE inventory.product_batch
    SET quantity = quantity + :quantityDelta,
        updated_at = now()
    WHERE product_id = :productId
      AND branch_id = :branchId
      AND batch_no = :batchNo
      AND :quantityDelta < 0
      AND quantity + :quantityDelta >= 0
      AND (:expiryDate IS NULL OR expiry_date IS NOT DISTINCT FROM :expiryDate)
    RETURNING id, quantity
)
SELECT id, quantity FROM positive_change
UNION ALL
SELECT id, quantity FROM negative_change
