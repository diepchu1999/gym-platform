-- P7.B Inventory Operations. Existing transfer/adjustment tables are empty.

CREATE SEQUENCE inventory.stock_transfer_code_seq;
CREATE SEQUENCE inventory.stock_adjustment_code_seq;

ALTER TABLE inventory.stock_transfer
    ALTER COLUMN code SET DEFAULT (
        'TRF-' || to_char(nextval('inventory.stock_transfer_code_seq'), 'FM000000')
    ),
    ADD COLUMN created_by BIGINT NOT NULL,
    ADD COLUMN dispatched_at timestamptz,
    ADD COLUMN completed_at timestamptz,
    ADD COLUMN cancelled_at timestamptz;

ALTER TABLE inventory.stock_transfer
    ADD CONSTRAINT ck_stock_transfer_lifecycle_times CHECK (
        (status = 'DRAFT'
            AND dispatched_at IS NULL
            AND completed_at IS NULL
            AND cancelled_at IS NULL)
        OR (status = 'IN_TRANSIT'
            AND dispatched_at IS NOT NULL
            AND completed_at IS NULL
            AND cancelled_at IS NULL)
        OR (status = 'COMPLETED'
            AND dispatched_at IS NOT NULL
            AND completed_at IS NOT NULL
            AND cancelled_at IS NULL)
        OR (status = 'CANCELLED'
            AND completed_at IS NULL
            AND cancelled_at IS NOT NULL)
    );

ALTER TABLE inventory.stock_adjustment
    ALTER COLUMN code SET DEFAULT (
        'ADJ-' || to_char(nextval('inventory.stock_adjustment_code_seq'), 'FM000000')
    ),
    ALTER COLUMN reason SET NOT NULL,
    ADD COLUMN product_batch_id BIGINT REFERENCES inventory.product_batch(id);

ALTER TABLE inventory.stock_adjustment
    ADD CONSTRAINT ck_stock_adjustment_non_zero CHECK (quantity_delta <> 0),
    ADD CONSTRAINT ck_stock_adjustment_reason CHECK (btrim(reason) <> '');

CREATE TABLE inventory.stock_transfer_batch (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    stock_transfer_id BIGINT      NOT NULL
        REFERENCES inventory.stock_transfer(id) ON DELETE CASCADE,
    source_batch_id   BIGINT      NOT NULL REFERENCES inventory.product_batch(id),
    batch_no          VARCHAR(60) NOT NULL,
    expiry_date       DATE,
    quantity          INT         NOT NULL CHECK (quantity > 0),
    created_at        timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ux_stock_transfer_source_batch
        UNIQUE (stock_transfer_id, source_batch_id)
);

CREATE INDEX ix_product_batch_fefo
    ON inventory.product_batch(product_id, branch_id, expiry_date, id)
    WHERE quantity > 0;

CREATE INDEX ix_stock_transfer_source_status
    ON inventory.stock_transfer(from_branch_id, status, created_at DESC);

CREATE INDEX ix_stock_transfer_destination_status
    ON inventory.stock_transfer(to_branch_id, status, created_at DESC);

CREATE INDEX ix_stock_adjustment_branch_created
    ON inventory.stock_adjustment(branch_id, created_at DESC);

CREATE FUNCTION inventory.enforce_batch_stock_consistency()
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
            RAISE EXCEPTION 'Product % does not track batches', affected_product_id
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
            'Batch aggregate % differs from inventory stock % for product %, branch %',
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

CREATE CONSTRAINT TRIGGER ck_batch_stock_consistency_from_batch
    AFTER INSERT OR UPDATE OR DELETE ON inventory.product_batch
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
    EXECUTE FUNCTION inventory.enforce_batch_stock_consistency();

CREATE CONSTRAINT TRIGGER ck_batch_stock_consistency_from_stock
    AFTER INSERT OR UPDATE OR DELETE ON inventory.inventory_stock
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
    EXECUTE FUNCTION inventory.enforce_batch_stock_consistency();

CREATE FUNCTION inventory.enforce_transfer_batch_total()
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
            'Transfer batch total % differs from transfer quantity % for transfer %',
            transferred_quantity,
            transfer_quantity,
            affected_transfer_id
            USING ERRCODE = '23514',
                  CONSTRAINT = 'ck_stock_transfer_batch_total';
    END IF;

    IF NOT tracked AND transferred_quantity <> 0 THEN
        RAISE EXCEPTION
            'Non-batch product transfer % cannot have batch details',
            affected_transfer_id
            USING ERRCODE = '23514',
                  CONSTRAINT = 'ck_untracked_transfer_has_no_batches';
    END IF;
    RETURN NULL;
END;
$$;

CREATE CONSTRAINT TRIGGER ck_stock_transfer_batch_total_from_transfer
    AFTER INSERT OR UPDATE OR DELETE ON inventory.stock_transfer
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
    EXECUTE FUNCTION inventory.enforce_transfer_batch_total();

CREATE CONSTRAINT TRIGGER ck_stock_transfer_batch_total_from_detail
    AFTER INSERT OR UPDATE OR DELETE ON inventory.stock_transfer_batch
    DEFERRABLE INITIALLY DEFERRED
    FOR EACH ROW
    EXECUTE FUNCTION inventory.enforce_transfer_batch_total();

SELECT public.apply_updated_at_triggers();
