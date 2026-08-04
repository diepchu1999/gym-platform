-- P3 Stage B: business-code defaults, payment/installment permissions, and
-- database-authoritative guards for payment-driven membership activation.

DO $$
BEGIN
    IF EXISTS (
        SELECT contract_id
        FROM membership.membership
        WHERE contract_id IS NOT NULL
        GROUP BY contract_id
        HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION 'Cannot enforce one membership per contract: duplicate contract_id found';
    END IF;

    IF EXISTS (
        SELECT order_id
        FROM payment.payment
        WHERE payment_status NOT IN ('FAILED', 'EXPIRED')
        GROUP BY order_id
        HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION 'Cannot enforce one live payment per order: duplicate order_id found';
    END IF;

    IF EXISTS (
        SELECT order_id
        FROM finance.installment_application
        WHERE status NOT IN ('REJECTED', 'CANCELLED')
        GROUP BY order_id
        HAVING count(*) > 1
    ) THEN
        RAISE EXCEPTION 'Cannot enforce one live installment per order: duplicate order_id found';
    END IF;
END $$;

CREATE SEQUENCE payment.payment_code_seq;
CREATE SEQUENCE finance.installment_application_code_seq;
CREATE SEQUENCE membership.membership_code_seq;

ALTER SEQUENCE payment.payment_code_seq
    OWNED BY payment.payment.payment_code;
ALTER SEQUENCE finance.installment_application_code_seq
    OWNED BY finance.installment_application.application_code;
ALTER SEQUENCE membership.membership_code_seq
    OWNED BY membership.membership.code;

ALTER TABLE payment.payment
    ALTER COLUMN payment_code
        SET DEFAULT ('PAY-' || to_char(nextval('payment.payment_code_seq'), 'FM000000'));

ALTER TABLE finance.installment_application
    ALTER COLUMN application_code
        SET DEFAULT ('INS-' || to_char(nextval('finance.installment_application_code_seq'), 'FM000000'));

ALTER TABLE membership.membership
    ALTER COLUMN code
        SET DEFAULT ('MBS-' || to_char(nextval('membership.membership_code_seq'), 'FM000000'));

CREATE UNIQUE INDEX ux_membership_contract_once
    ON membership.membership(contract_id)
    WHERE contract_id IS NOT NULL;

-- FAILED/EXPIRED attempts are terminal and do not block a replacement attempt.
CREATE UNIQUE INDEX ux_payment_one_live_per_order
    ON payment.payment(order_id)
    WHERE payment_status NOT IN ('FAILED', 'EXPIRED');

CREATE UNIQUE INDEX ux_installment_one_live_per_order
    ON finance.installment_application(order_id)
    WHERE status NOT IN ('REJECTED', 'CANCELLED');

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    ('PAYMENT_VIEW',       'payment', 'View payments'),
    ('PAYMENT_INITIATE',   'payment', 'Initiate an online payment'),
    ('PAYMENT_RECORD',     'payment', 'Record a counter payment'),
    ('INSTALLMENT_CREATE', 'finance', 'Create an installment application'),
    ('INSTALLMENT_MANAGE', 'finance', 'Manage installment decisions and disbursement')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'PAYMENT_VIEW'),
          ('OPERATION_MANAGER', 'PAYMENT_VIEW'),
          ('BRANCH_MANAGER', 'PAYMENT_VIEW'),
          ('ACCOUNTANT', 'PAYMENT_VIEW'),
          ('RECEPTIONIST', 'PAYMENT_VIEW'),
          ('SALES', 'PAYMENT_VIEW'),

          ('SUPER_ADMIN', 'PAYMENT_INITIATE'),
          ('OPERATION_MANAGER', 'PAYMENT_INITIATE'),
          ('BRANCH_MANAGER', 'PAYMENT_INITIATE'),
          ('ACCOUNTANT', 'PAYMENT_INITIATE'),
          ('RECEPTIONIST', 'PAYMENT_INITIATE'),
          ('SALES', 'PAYMENT_INITIATE'),

          ('SUPER_ADMIN', 'PAYMENT_RECORD'),
          ('OPERATION_MANAGER', 'PAYMENT_RECORD'),
          ('BRANCH_MANAGER', 'PAYMENT_RECORD'),
          ('ACCOUNTANT', 'PAYMENT_RECORD'),
          ('RECEPTIONIST', 'PAYMENT_RECORD'),

          ('SUPER_ADMIN', 'INSTALLMENT_CREATE'),
          ('OPERATION_MANAGER', 'INSTALLMENT_CREATE'),
          ('BRANCH_MANAGER', 'INSTALLMENT_CREATE'),
          ('ACCOUNTANT', 'INSTALLMENT_CREATE'),
          ('RECEPTIONIST', 'INSTALLMENT_CREATE'),
          ('SALES', 'INSTALLMENT_CREATE'),

          ('SUPER_ADMIN', 'INSTALLMENT_MANAGE'),
          ('OPERATION_MANAGER', 'INSTALLMENT_MANAGE'),
          ('BRANCH_MANAGER', 'INSTALLMENT_MANAGE'),
          ('ACCOUNTANT', 'INSTALLMENT_MANAGE')
     ) AS grant_matrix(role_code, permission_code)
         JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
         JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;
