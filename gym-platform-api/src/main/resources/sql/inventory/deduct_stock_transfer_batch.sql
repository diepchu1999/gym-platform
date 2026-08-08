WITH batch_change AS (
    UPDATE inventory.product_batch
    SET quantity = quantity - :quantity,
        updated_at = now()
    WHERE id = :batchId
      AND quantity >= :quantity
    RETURNING id, quantity
), transfer_detail AS (
    INSERT INTO inventory.stock_transfer_batch(
        stock_transfer_id,
        source_batch_id,
        batch_no,
        expiry_date,
        quantity
    )
    SELECT :transferId,
           batch_change.id,
           :batchNo,
           :expiryDate,
           :quantity
    FROM batch_change
    RETURNING id
)
SELECT batch_change.id,
       batch_change.quantity
FROM batch_change
CROSS JOIN transfer_detail
