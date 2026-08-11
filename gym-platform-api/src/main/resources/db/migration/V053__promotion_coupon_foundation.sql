-- P8.C Promotion/Coupon: order price snapshots, coupon reservation lifecycle,
-- race-safe usage limits, and promotion permissions.

ALTER TABLE payment.customer_order
    ADD COLUMN subtotal_amount NUMERIC(14,2) NOT NULL DEFAULT 0,
    ADD COLUMN discount_amount NUMERIC(14,2) NOT NULL DEFAULT 0;

UPDATE payment.customer_order
SET subtotal_amount = total_amount,
    discount_amount = 0;

ALTER TABLE payment.customer_order
    ADD CONSTRAINT ck_customer_order_price_breakdown
        CHECK (
            subtotal_amount >= 0
            AND discount_amount >= 0
            AND discount_amount <= subtotal_amount
            AND total_amount = subtotal_amount - discount_amount
        );

ALTER TABLE promotion.coupon
    ADD CONSTRAINT ck_coupon_percentage_value
        CHECK (discount_type <> 'PERCENT' OR discount_value <= 100),
    ADD CONSTRAINT ck_coupon_usage_limit
        CHECK (usage_limit IS NULL OR usage_limit > 0),
    ADD CONSTRAINT ck_coupon_used_count_limit
        CHECK (usage_limit IS NULL OR used_count <= usage_limit),
    ADD CONSTRAINT ck_coupon_per_member_limit
        CHECK (per_member_limit > 0),
    ADD CONSTRAINT ck_coupon_valid_window
        CHECK (valid_from IS NULL OR valid_to IS NULL OR valid_to > valid_from);

ALTER TABLE promotion.coupon_redemption
    ADD COLUMN status VARCHAR(12) NOT NULL DEFAULT 'CONSUMED'
        CHECK (status IN ('RESERVED', 'CONSUMED', 'RELEASED')),
    ADD COLUMN reserved_at timestamptz,
    ADD COLUMN expires_at timestamptz,
    ADD COLUMN consumed_at timestamptz,
    ADD COLUMN released_at timestamptz,
    ADD COLUMN subtotal_amount NUMERIC(14,2) NOT NULL DEFAULT 0
        CHECK (subtotal_amount >= 0),
    ADD COLUMN discount_amount NUMERIC(14,2) NOT NULL DEFAULT 0
        CHECK (discount_amount >= 0 AND discount_amount <= subtotal_amount),
    ADD COLUMN total_amount NUMERIC(14,2) NOT NULL DEFAULT 0
        CHECK (total_amount >= 0),
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'VND',
    ADD COLUMN order_type VARCHAR(20) NOT NULL DEFAULT 'PACKAGE',
    ADD COLUMN student_eligibility_verified BOOLEAN NOT NULL DEFAULT false;

-- Existing rows represent already redeemed coupons. Preserve that history before
-- replacing the old one-shot timestamp with the explicit reservation lifecycle.
UPDATE promotion.coupon_redemption
SET reserved_at = redeemed_at,
    expires_at = redeemed_at,
    consumed_at = redeemed_at;

ALTER TABLE promotion.coupon_redemption
    ALTER COLUMN reserved_at SET NOT NULL,
    ALTER COLUMN reserved_at SET DEFAULT now(),
    ALTER COLUMN status SET DEFAULT 'RESERVED',
    DROP COLUMN redeemed_at,
    ADD CONSTRAINT ck_coupon_redemption_price_breakdown
        CHECK (total_amount = subtotal_amount - discount_amount),
    ADD CONSTRAINT ck_coupon_redemption_lifecycle
        CHECK (
            (status = 'RESERVED' AND expires_at IS NOT NULL
                AND consumed_at IS NULL AND released_at IS NULL)
            OR (status = 'CONSUMED' AND expires_at IS NOT NULL
                AND consumed_at IS NOT NULL AND released_at IS NULL)
            OR (status = 'RELEASED' AND expires_at IS NOT NULL
                AND consumed_at IS NULL AND released_at IS NOT NULL)
        );

CREATE INDEX ix_coupon_redemption_coupon_member_status
    ON promotion.coupon_redemption(coupon_id, member_id, status);

CREATE INDEX ix_coupon_redemption_expired_reserved
    ON promotion.coupon_redemption(expires_at, id)
    WHERE status = 'RESERVED';

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    ('PROMOTION_VIEW', 'promotion', 'View promotion and coupon catalog'),
    ('PROMOTION_MANAGE', 'promotion', 'Create, update, pause, and activate coupons')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'PROMOTION_VIEW'),
          ('OPERATION_MANAGER', 'PROMOTION_VIEW'),
          ('BRANCH_MANAGER', 'PROMOTION_VIEW'),
          ('MARKETING_STAFF', 'PROMOTION_VIEW'),
          ('SALES', 'PROMOTION_VIEW'),
          ('RECEPTIONIST', 'PROMOTION_VIEW'),

          ('SUPER_ADMIN', 'PROMOTION_MANAGE'),
          ('OPERATION_MANAGER', 'PROMOTION_MANAGE'),
          ('MARKETING_STAFF', 'PROMOTION_MANAGE')
     ) AS grant_matrix(role_code, permission_code)
         JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
         JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;
