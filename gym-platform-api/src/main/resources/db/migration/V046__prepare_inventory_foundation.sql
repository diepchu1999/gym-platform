-- P7.A Inventory Foundation. Existing P7 tables are empty.

CREATE SEQUENCE inventory.product_partner_code_seq;
CREATE SEQUENCE inventory.product_sku_seq;
CREATE SEQUENCE inventory.purchase_order_code_seq;

ALTER TABLE inventory.product_partner
    ALTER COLUMN code SET DEFAULT (
        'PAR-' || to_char(nextval('inventory.product_partner_code_seq'), 'FM000000')
    );

ALTER TABLE inventory.product
    ALTER COLUMN sku SET DEFAULT (
        'SKU-' || to_char(nextval('inventory.product_sku_seq'), 'FM000000')
    ),
    DROP COLUMN is_pantry;

ALTER TABLE inventory.purchase_order
    ALTER COLUMN po_code SET DEFAULT (
        'PO-' || to_char(nextval('inventory.purchase_order_code_seq'), 'FM000000')
    );

ALTER TABLE inventory.inventory_stock
    ADD CONSTRAINT ck_inventory_low_stock_threshold
        CHECK (low_stock_threshold >= 0);

ALTER TABLE inventory.stock_movement
    ADD CONSTRAINT ck_stock_movement_signed_quantity CHECK (
        (movement_type IN ('IMPORT', 'TRANSFER_IN', 'RETURN') AND quantity > 0)
        OR (movement_type IN ('SALE', 'TRANSFER_OUT') AND quantity < 0)
        OR (movement_type = 'ADJUSTMENT' AND quantity <> 0)
    );

ALTER TABLE inventory.purchase_order_item
    ADD CONSTRAINT ux_purchase_order_product UNIQUE (purchase_order_id, product_id),
    ADD CONSTRAINT ck_purchase_order_item_line_amount
        CHECK (line_amount = quantity * unit_cost);

CREATE UNIQUE INDEX ux_stock_movement_business_action
    ON inventory.stock_movement(
        movement_type,
        reference_type,
        reference_id,
        product_id,
        branch_id
    )
    WHERE reference_type IS NOT NULL AND reference_id IS NOT NULL;

CREATE INDEX ix_inventory_stock_branch_updated
    ON inventory.inventory_stock(branch_id, updated_at DESC);

CREATE INDEX ix_stock_movement_branch_created
    ON inventory.stock_movement(branch_id, created_at DESC);

CREATE INDEX ix_purchase_order_branch_created
    ON inventory.purchase_order(branch_id, created_at DESC);

INSERT INTO identity.rbac_permission (code, module, description)
VALUES ('INVENTORY_VIEW', 'inventory', 'View product catalog, branch stock, and purchase orders')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN'),
          ('OPERATION_MANAGER'),
          ('BRANCH_MANAGER'),
          ('RECEPTIONIST'),
          ('ACCOUNTANT'),
          ('PARTNER_MANAGER')
     ) AS grant_matrix(role_code)
         JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
         JOIN identity.rbac_permission permission ON permission.code = 'INVENTORY_VIEW'
ON CONFLICT (role_id, permission_id) DO NOTHING;
