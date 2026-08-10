WITH candidate AS (
    SELECT id, status
    FROM inventory.stock_transfer
    WHERE code = :code
      AND status IN ('DRAFT', 'IN_TRANSIT')
    FOR UPDATE
), updated AS (
    UPDATE inventory.stock_transfer transfer
    SET status = 'CANCELLED',
        cancelled_at = now(),
        updated_at = now()
    FROM candidate
    WHERE transfer.id = candidate.id
    RETURNING transfer.id, candidate.status AS previous_status
)
SELECT id, previous_status
FROM updated
