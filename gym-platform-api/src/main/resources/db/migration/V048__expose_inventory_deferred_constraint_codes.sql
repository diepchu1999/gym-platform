-- PostgreSQL keeps RAISE's CONSTRAINT field out of SQLException.getMessage(). Include the
-- stable code in the message so commit-time violations can use SqlErrors.mentionsConstraint.

CREATE OR REPLACE FUNCTION inventory.enforce_batch_stock_consistency()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    affected_product_id BIGINT;
    affected_branch_id  BIGINT;
    batch_tracking      BOOLEAN;
    stock_quantity      BIGINT;
    batch_quantity      BIGINT;
BEGIN
    IF TG_OP = 'DELETE' THEN
        affected_product_id := OLD.product_id;
        affected_branch_id := OLD.branch_id;
    ELSE
        affected_product_id := NEW.product_id;
        affected_branch_id := NEW.branch_id;
    END IF;

    SELECT track_batch
    INTO batch_tracking
    FROM inventory.product
    WHERE id = affected_product_id;

    IF batch_tracking IS NOT TRUE THEN
        IF TG_TABLE_NAME = 'product_batch' AND TG_OP <> 'DELETE' THEN
            RAISE EXCEPTION
                '[ck_product_batch_requires_tracking] Product % does not track batches',
                affected_product_id
                USING ERRCODE = '23514',
                      CONSTRAINT = 'ck_product_batch_requires_tracking';
        END IF;
        RETURN NULL;
    END IF;

    SELECT COALESCE(MAX(quantity), 0)
    INTO stock_quantity
    FROM inventory.inventory_stock
    WHERE product_id = affected_product_id
      AND branch_id = affected_branch_id;

    SELECT COALESCE(SUM(quantity), 0)
    INTO batch_quantity
    FROM inventory.product_batch
    WHERE product_id = affected_product_id
      AND branch_id = affected_branch_id;

    IF stock_quantity <> batch_quantity THEN
        RAISE EXCEPTION
            '[ck_batch_stock_consistency] Batch aggregate % differs from inventory stock % for product %, branch %',
            batch_quantity,
            stock_quantity,
            affected_product_id,
            affected_branch_id
            USING ERRCODE = '23514',
                  CONSTRAINT = 'ck_batch_stock_consistency';
    END IF;
    RETURN NULL;
END;
$$;

CREATE OR REPLACE FUNCTION inventory.enforce_transfer_batch_total()
RETURNS trigger
LANGUAGE plpgsql
AS $$
DECLARE
    affected_transfer_id BIGINT;
    tracked              BOOLEAN;
    transfer_quantity    INT;
    transferred_quantity BIGINT;
    transfer_dispatched  timestamptz;
BEGIN
    IF TG_TABLE_NAME = 'stock_transfer' THEN
        affected_transfer_id := CASE WHEN TG_OP = 'DELETE' THEN OLD.id ELSE NEW.id END;
    ELSE
        affected_transfer_id := CASE
            WHEN TG_OP = 'DELETE' THEN OLD.stock_transfer_id
            ELSE NEW.stock_transfer_id
        END;
    END IF;

    SELECT product.track_batch,
           transfer.quantity,
           transfer.dispatched_at
    INTO tracked, transfer_quantity, transfer_dispatched
    FROM inventory.stock_transfer transfer
    JOIN inventory.product product ON product.id = transfer.product_id
    WHERE transfer.id = affected_transfer_id;

    IF NOT FOUND THEN
        RETURN NULL;
    END IF;

    SELECT COALESCE(SUM(quantity), 0)
    INTO transferred_quantity
    FROM inventory.stock_transfer_batch
    WHERE stock_transfer_id = affected_transfer_id;

    IF tracked AND transfer_dispatched IS NOT NULL
       AND transferred_quantity <> transfer_quantity THEN
        RAISE EXCEPTION
            '[ck_stock_transfer_batch_total] Transfer batch total % differs from transfer quantity % for transfer %',
            transferred_quantity,
            transfer_quantity,
            affected_transfer_id
            USING ERRCODE = '23514',
                  CONSTRAINT = 'ck_stock_transfer_batch_total';
    END IF;

    IF NOT tracked AND transferred_quantity <> 0 THEN
        RAISE EXCEPTION
            '[ck_untracked_transfer_has_no_batches] Non-batch product transfer % cannot have batch details',
            affected_transfer_id
            USING ERRCODE = '23514',
                  CONSTRAINT = 'ck_untracked_transfer_has_no_batches';
    END IF;
    RETURN NULL;
END;
$$;
