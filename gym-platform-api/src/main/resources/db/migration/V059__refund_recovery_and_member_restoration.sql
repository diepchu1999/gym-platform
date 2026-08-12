-- P11: manager-approved service recovery, manual refund settlement, and member restoration.

ALTER TABLE booking.booking_interruption
    ADD COLUMN reviewed_by_staff_id BIGINT,
    ADD COLUMN reviewed_at timestamptz,
    ADD COLUMN decision_reason TEXT;

-- Preserve decisions made before P11 while making the reviewer fields usable immediately.
UPDATE booking.booking_interruption
SET reviewed_by_staff_id = created_by_staff_id,
    reviewed_at = created_at,
    decision_reason = 'Legacy decision imported during V059'
WHERE approval_status IN ('APPROVED', 'REJECTED')
  AND reviewed_by_staff_id IS NULL;

ALTER TABLE booking.booking_interruption
    ADD CONSTRAINT ck_interruption_review_flow CHECK (
        (approval_status IN ('NOT_REQUIRED', 'PENDING_APPROVAL')
            AND reviewed_by_staff_id IS NULL
            AND reviewed_at IS NULL
            AND decision_reason IS NULL)
        OR
        (approval_status IN ('APPROVED', 'REJECTED')
            AND reviewed_by_staff_id IS NOT NULL
            AND reviewed_at IS NOT NULL
            AND decision_reason IS NOT NULL
            AND btrim(decision_reason) <> '')
    );

CREATE INDEX ix_booking_interruption_approval_queue
    ON booking.booking_interruption(approval_status, occurred_at, id)
    WHERE approval_status = 'PENDING_APPROVAL';

CREATE SEQUENCE payment.refund_code_seq;

SELECT setval(
    'payment.refund_code_seq',
    COALESCE((
        SELECT max(substring(refund_code FROM '^RFD-([0-9]+)$')::BIGINT) + 1
        FROM payment.refund
        WHERE refund_code ~ '^RFD-[0-9]+$'
    ), 1),
    false
);

ALTER SEQUENCE payment.refund_code_seq OWNED BY payment.refund.refund_code;

ALTER TABLE payment.refund
    ALTER COLUMN refund_code SET DEFAULT (
        'RFD-' || to_char(nextval('payment.refund_code_seq'), 'FM000000')
    ),
    ALTER COLUMN payment_id DROP NOT NULL,
    ADD COLUMN order_id BIGINT REFERENCES payment.customer_order(id),
    ADD COLUMN branch_id BIGINT,
    ADD COLUMN source_interruption_code VARCHAR(30),
    ADD COLUMN approved_by_staff_id BIGINT,
    ADD COLUMN completed_by_staff_id BIGINT,
    ADD COLUMN completion_note TEXT;

UPDATE payment.refund refund
SET order_id = source.order_id,
    branch_id = source.branch_id
FROM (
    SELECT payment.id AS payment_id,
           payment.order_id,
           customer_order.branch_id
    FROM payment.payment payment
    JOIN payment.customer_order customer_order ON customer_order.id = payment.order_id
) source
WHERE refund.payment_id = source.payment_id;

CREATE UNIQUE INDEX ux_refund_source_interruption
    ON payment.refund(source_interruption_code)
    WHERE source_interruption_code IS NOT NULL;

CREATE INDEX ix_refund_branch_status_created
    ON payment.refund(branch_id, status, created_at DESC, id DESC)
    WHERE branch_id IS NOT NULL;

ALTER TABLE payment.refund
    ADD CONSTRAINT ck_refund_recovery_source CHECK (
        source_interruption_code IS NULL
        OR (
            payment_id IS NULL
            AND order_id IS NOT NULL
            AND branch_id IS NOT NULL
            AND approved_by_staff_id IS NOT NULL
            AND amount > 0
        )
    ),
    ADD CONSTRAINT ck_refund_recovery_completion CHECK (
        source_interruption_code IS NULL
        OR (status = 'PENDING'
            AND completed_by_staff_id IS NULL
            AND completion_note IS NULL
            AND refunded_at IS NULL)
        OR (status = 'COMPLETED'
            AND completed_by_staff_id IS NOT NULL
            AND completed_by_staff_id <> approved_by_staff_id
            AND completion_note IS NOT NULL
            AND btrim(completion_note) <> ''
            AND refunded_at IS NOT NULL)
        OR status = 'FAILED'
    );

CREATE TABLE payment.refund_allocation (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    refund_id  BIGINT NOT NULL REFERENCES payment.refund(id),
    payment_id BIGINT NOT NULL REFERENCES payment.payment(id),
    amount     NUMERIC(14,2) NOT NULL CHECK (amount > 0),
    created_at timestamptz NOT NULL DEFAULT now(),
    UNIQUE (refund_id, payment_id)
);

INSERT INTO payment.refund_allocation(refund_id, payment_id, amount)
SELECT id, payment_id, amount
FROM payment.refund
WHERE payment_id IS NOT NULL
ON CONFLICT (refund_id, payment_id) DO NOTHING;

CREATE INDEX ix_refund_allocation_payment
    ON payment.refund_allocation(payment_id, refund_id);

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    ('BOOKING_REFUND_APPROVE', 'recovery', 'Approve or reject booking interruption recovery'),
    ('REFUND_SETTLE', 'payment', 'Record completion of an externally paid refund'),
    ('MEMBER_STATUS_RESTORE', 'member', 'Restore an inactive or suspended member')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'BOOKING_REFUND_APPROVE'),
          ('OPERATION_MANAGER', 'BOOKING_REFUND_APPROVE'),
          ('BRANCH_MANAGER', 'BOOKING_REFUND_APPROVE'),
          ('SUPER_ADMIN', 'REFUND_SETTLE'),
          ('ACCOUNTANT', 'REFUND_SETTLE'),
          ('SUPER_ADMIN', 'MEMBER_STATUS_RESTORE'),
          ('OPERATION_MANAGER', 'MEMBER_STATUS_RESTORE'),
          ('BRANCH_MANAGER', 'MEMBER_STATUS_RESTORE')
     ) AS grant_matrix(role_code, permission_code)
JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;

SELECT public.apply_updated_at_triggers();
