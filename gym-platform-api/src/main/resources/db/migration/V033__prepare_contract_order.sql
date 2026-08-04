-- P3 Stage A: contract/order business codes, order idempotency, read permission,
-- and paging indexes. Existing contract/order tables are empty at rollout.

CREATE SEQUENCE contract.contract_code_seq;
CREATE SEQUENCE payment.customer_order_code_seq;

ALTER SEQUENCE contract.contract_code_seq
    OWNED BY contract.contract.contract_code;
ALTER SEQUENCE payment.customer_order_code_seq
    OWNED BY payment.customer_order.order_code;

ALTER TABLE contract.contract
    ALTER COLUMN contract_code
        SET DEFAULT ('CTR-' || to_char(nextval('contract.contract_code_seq'), 'FM000000'));

ALTER TABLE payment.customer_order
    ALTER COLUMN order_code
        SET DEFAULT ('ORD-' || to_char(nextval('payment.customer_order_code_seq'), 'FM000000')),
    ADD COLUMN idempotency_key VARCHAR(100),
    ADD COLUMN request_fingerprint VARCHAR(64),
    ADD CONSTRAINT ck_customer_order_idempotency_pair
        CHECK (
            (idempotency_key IS NULL AND request_fingerprint IS NULL)
            OR (idempotency_key IS NOT NULL AND request_fingerprint IS NOT NULL)
        );

CREATE UNIQUE INDEX ux_customer_order_idempotency_key
    ON payment.customer_order(idempotency_key)
    WHERE idempotency_key IS NOT NULL;

CREATE INDEX ix_customer_order_branch_created
    ON payment.customer_order(branch_id, created_at DESC, id DESC);

CREATE INDEX ix_customer_order_branch_member_created
    ON payment.customer_order(branch_id, member_id, created_at DESC, id DESC);

INSERT INTO identity.rbac_permission (code, module, description)
VALUES ('ORDER_VIEW', 'payment', 'View customer orders and linked contracts')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'ORDER_VIEW'),
          ('OPERATION_MANAGER', 'ORDER_VIEW'),
          ('BRANCH_MANAGER', 'ORDER_VIEW'),
          ('ACCOUNTANT', 'ORDER_VIEW'),
          ('RECEPTIONIST', 'ORDER_VIEW'),
          ('SALES', 'ORDER_VIEW')
     ) AS grant_matrix(role_code, permission_code)
         JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
         JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;
