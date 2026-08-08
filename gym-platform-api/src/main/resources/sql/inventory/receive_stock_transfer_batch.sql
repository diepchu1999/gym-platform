INSERT INTO inventory.product_batch(
    product_id,
    branch_id,
    batch_no,
    expiry_date,
    quantity
)
VALUES (
    :productId,
    :branchId,
    :batchNo,
    :expiryDate,
    :quantity
)
ON CONFLICT (product_id, branch_id, batch_no) DO UPDATE
    SET quantity = inventory.product_batch.quantity + EXCLUDED.quantity,
        updated_at = now()
    WHERE inventory.product_batch.expiry_date IS NOT DISTINCT FROM EXCLUDED.expiry_date
RETURNING id, quantity
