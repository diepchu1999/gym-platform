\set ON_ERROR_STOP on

BEGIN;

CREATE TEMP TABLE p7c_order_ids ON COMMIT DROP AS
SELECT customer_order.id
FROM payment.customer_order customer_order
JOIN member.member_profile member ON member.id = customer_order.member_id
WHERE member.code = 'MEM-P7C-SALE'
  AND customer_order.order_type IN ('POS_PRODUCT', 'PANTRY');

CREATE TEMP TABLE p7c_order_item_ids ON COMMIT DROP AS
SELECT item.id
FROM payment.customer_order_item item
WHERE item.order_id IN (SELECT id FROM p7c_order_ids);

DELETE FROM payment.payment
WHERE order_id IN (SELECT id FROM p7c_order_ids);

DELETE FROM inventory.stock_movement
WHERE reference_type = 'CUSTOMER_ORDER_ITEM'
  AND reference_id IN (SELECT id FROM p7c_order_item_ids);

DELETE FROM payment.customer_order_item
WHERE order_id IN (SELECT id FROM p7c_order_ids);

DELETE FROM payment.customer_order
WHERE id IN (SELECT id FROM p7c_order_ids);

INSERT INTO branch.branch_branch (code, name, city, status)
VALUES ('BR-P7C', 'P7.C Inventory Sale Branch', 'Ho Chi Minh City', 'ACTIVE')
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    status = 'ACTIVE';

INSERT INTO member.member_profile (code, full_name, home_branch_id, status)
SELECT 'MEM-P7C-SALE',
       'P7.C Inventory Sale Member',
       branch.id,
       'ACTIVE'
FROM branch.branch_branch branch
WHERE branch.code = 'BR-P7C'
ON CONFLICT (code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    home_branch_id = EXCLUDED.home_branch_id,
    status = 'ACTIVE';

INSERT INTO inventory.product_partner (code, name, type, contact, active)
VALUES ('PAR-P7C', 'P7.C Fixture Partner', 'PARTNER', 'postman-local-only', true)
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    type = 'PARTNER',
    contact = EXCLUDED.contact,
    active = true;

INSERT INTO inventory.product (
    sku,
    name,
    category,
    product_type,
    partner_id,
    price,
    currency,
    track_batch,
    active
)
SELECT fixture.sku,
       fixture.name,
       fixture.category,
       fixture.product_type,
       partner.id,
       fixture.price,
       'VND',
       fixture.track_batch,
       true
FROM inventory.product_partner partner
CROSS JOIN (VALUES
    ('SKU-P7C-POS', 'P7.C Training Gloves', 'ACCESSORY', 'GYM_SUPPORT', 20000::numeric, false),
    ('SKU-P7C-PANTRY', 'P7.C Mineral Water', 'DRINK', 'PANTRY', 15000::numeric, false),
    ('SKU-P7C-LAST', 'P7.C Last Stock Race', 'SUPPLEMENT', 'SUPPLEMENT', 50000::numeric, false),
    ('SKU-P7C-FEFO', 'P7.C FEFO Supplement', 'SUPPLEMENT', 'SUPPLEMENT', 30000::numeric, true)
) AS fixture(sku, name, category, product_type, price, track_batch)
WHERE partner.code = 'PAR-P7C'
ON CONFLICT (sku) DO UPDATE
SET name = EXCLUDED.name,
    category = EXCLUDED.category,
    product_type = EXCLUDED.product_type,
    partner_id = EXCLUDED.partner_id,
    price = EXCLUDED.price,
    currency = 'VND',
    track_batch = EXCLUDED.track_batch,
    active = true;

CREATE TEMP TABLE p7c_product_ids ON COMMIT DROP AS
SELECT product.id
FROM inventory.product product
WHERE product.sku IN (
    'SKU-P7C-POS',
    'SKU-P7C-PANTRY',
    'SKU-P7C-LAST',
    'SKU-P7C-FEFO'
);

DELETE FROM inventory.stock_movement
WHERE product_id IN (SELECT id FROM p7c_product_ids)
  AND branch_id = (SELECT id FROM branch.branch_branch WHERE code = 'BR-P7C');

DELETE FROM inventory.product_batch
WHERE product_id IN (SELECT id FROM p7c_product_ids)
  AND branch_id = (SELECT id FROM branch.branch_branch WHERE code = 'BR-P7C');

DELETE FROM inventory.inventory_stock
WHERE product_id IN (SELECT id FROM p7c_product_ids)
  AND branch_id = (SELECT id FROM branch.branch_branch WHERE code = 'BR-P7C');

INSERT INTO inventory.inventory_stock (
    product_id,
    branch_id,
    quantity,
    low_stock_threshold
)
SELECT product.id,
       branch.id,
       CASE product.sku
           WHEN 'SKU-P7C-POS' THEN 5
           WHEN 'SKU-P7C-PANTRY' THEN 5
           WHEN 'SKU-P7C-LAST' THEN 1
           WHEN 'SKU-P7C-FEFO' THEN 6
       END,
       1
FROM inventory.product product
CROSS JOIN branch.branch_branch branch
WHERE product.id IN (SELECT id FROM p7c_product_ids)
  AND branch.code = 'BR-P7C';

INSERT INTO inventory.product_batch (
    product_id,
    branch_id,
    batch_no,
    expiry_date,
    quantity
)
SELECT product.id,
       branch.id,
       fixture.batch_no,
       fixture.expiry_date,
       fixture.quantity
FROM inventory.product product
CROSS JOIN branch.branch_branch branch
CROSS JOIN (VALUES
    ('P7C-NEAREST', ((now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date + 10), 2),
    ('P7C-LATER', ((now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date + 30), 3),
    ('P7C-NO-EXPIRY', NULL::date, 1)
) AS fixture(batch_no, expiry_date, quantity)
WHERE product.sku = 'SKU-P7C-FEFO'
  AND branch.code = 'BR-P7C';

INSERT INTO inventory.stock_movement (
    product_id,
    branch_id,
    movement_type,
    quantity,
    reference_type,
    reference_id,
    reference_code,
    created_by
)
SELECT product.id,
       branch.id,
       'IMPORT',
       stock.quantity,
       'P7C_FIXTURE',
       product.id,
       'P7C-FIXTURE',
       staff.id
FROM inventory.product product
JOIN inventory.inventory_stock stock ON stock.product_id = product.id
CROSS JOIN branch.branch_branch branch
CROSS JOIN staff.staff_staff staff
WHERE product.id IN (SELECT id FROM p7c_product_ids)
  AND branch.code = 'BR-P7C'
  AND stock.branch_id = branch.id
  AND staff.employee_code = 'STF-ADMIN';

COMMIT;

SELECT product.sku,
       stock.quantity,
       product.track_batch,
       COALESCE(SUM(batch.quantity), 0) AS batch_quantity
FROM inventory.product product
JOIN inventory.inventory_stock stock ON stock.product_id = product.id
JOIN branch.branch_branch branch ON branch.id = stock.branch_id
LEFT JOIN inventory.product_batch batch
       ON batch.product_id = product.id
      AND batch.branch_id = branch.id
WHERE branch.code = 'BR-P7C'
  AND product.sku LIKE 'SKU-P7C-%'
GROUP BY product.sku, stock.quantity, product.track_batch
ORDER BY product.sku;
