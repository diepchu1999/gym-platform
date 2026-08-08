ALTER TABLE inventory.stock_movement
    ADD COLUMN reference_code VARCHAR(40);

CREATE INDEX ix_product_batch_expired_with_stock
    ON inventory.product_batch(branch_id, expiry_date, product_id)
    WHERE quantity > 0 AND expiry_date IS NOT NULL;
