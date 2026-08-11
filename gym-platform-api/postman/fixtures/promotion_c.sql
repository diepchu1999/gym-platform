\set ON_ERROR_STOP on

BEGIN;

CREATE TEMP TABLE promotion_fixture_orders ON COMMIT DROP AS
SELECT id, contract_id
FROM payment.customer_order
WHERE idempotency_key IN (
    'p8-c-valid-order',
    'p8-c-expired-order',
    'p8-c-race-a',
    'p8-c-race-b',
    'p8-c-member-first',
    'p8-c-member-second'
);

DELETE FROM payment.refund
WHERE payment_id IN (
    SELECT id
    FROM payment.payment
    WHERE order_id IN (SELECT id FROM promotion_fixture_orders)
);

DELETE FROM payment.payment
WHERE order_id IN (SELECT id FROM promotion_fixture_orders);

DELETE FROM membership.membership
WHERE contract_id IN (
    SELECT contract_id
    FROM promotion_fixture_orders
    WHERE contract_id IS NOT NULL
);

DELETE FROM promotion.coupon_redemption
WHERE order_id IN (SELECT id FROM promotion_fixture_orders)
   OR coupon_id IN (
       SELECT id
       FROM promotion.coupon
       WHERE code IN (
           'CP-P8-VALID',
           'CP-P8-EXPIRED',
           'CP-P8-RACE',
           'CP-P8-MEMBER'
       )
   );

DELETE FROM payment.customer_order
WHERE id IN (SELECT id FROM promotion_fixture_orders);

DELETE FROM contract.contract
WHERE id IN (
    SELECT contract_id
    FROM promotion_fixture_orders
    WHERE contract_id IS NOT NULL
);

DELETE FROM promotion.coupon
WHERE code IN (
    'CP-P8-VALID',
    'CP-P8-EXPIRED',
    'CP-P8-RACE',
    'CP-P8-MEMBER'
);

INSERT INTO branch.branch_branch (code, name, city, status)
VALUES ('BR-PROMO', 'Promotion Smoke Branch', 'Ho Chi Minh City', 'ACTIVE')
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    city = EXCLUDED.city,
    status = 'ACTIVE';

INSERT INTO member.member_profile (code, full_name, home_branch_id, status)
SELECT fixture.code, fixture.full_name, branch.id, 'ACTIVE'
FROM (VALUES
          ('MEM-PROMO-A', 'Promotion Member A'),
          ('MEM-PROMO-B', 'Promotion Member B')
     ) AS fixture(code, full_name)
CROSS JOIN branch.branch_branch branch
WHERE branch.code = 'BR-PROMO'
ON CONFLICT (code) DO UPDATE
SET full_name = EXCLUDED.full_name,
    home_branch_id = EXCLUDED.home_branch_id,
    status = 'ACTIVE';

INSERT INTO membership.package_plan (
    code,
    name,
    package_type,
    duration_days,
    price,
    currency,
    installment_allowed,
    is_active
)
VALUES (
    'PP-PROMO-MONTHLY',
    'Promotion Monthly Package',
    'MONTHLY',
    30,
    1000000.00,
    'VND',
    false,
    true
)
ON CONFLICT (code) DO UPDATE
SET name = EXCLUDED.name,
    package_type = EXCLUDED.package_type,
    duration_days = EXCLUDED.duration_days,
    price = EXCLUDED.price,
    currency = EXCLUDED.currency,
    installment_allowed = EXCLUDED.installment_allowed,
    is_active = EXCLUDED.is_active;

COMMIT;
