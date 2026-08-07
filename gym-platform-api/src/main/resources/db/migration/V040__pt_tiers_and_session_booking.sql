-- P6.B2 PT tiers, paid session passes, and vertical booking ownership.

CREATE SEQUENCE pt.trainer_tier_code_seq;
CREATE SEQUENCE pt.pt_session_pass_code_seq;

CREATE TABLE pt.trainer_tier (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code        VARCHAR(40)  NOT NULL UNIQUE DEFAULT (
        'PTT-' || to_char(nextval('pt.trainer_tier_code_seq'), 'FM000000')
    ),
    name        VARCHAR(120) NOT NULL CHECK (btrim(name) <> ''),
    description TEXT,
    status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE','INACTIVE')),
    sort_order  INT          NOT NULL DEFAULT 0,
    created_at  timestamptz  NOT NULL DEFAULT now(),
    updated_at  timestamptz  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_trainer_tier_name_ci
    ON pt.trainer_tier(lower(btrim(name)));

ALTER TABLE pt.trainer_profile
    ADD COLUMN trainer_tier_id BIGINT NOT NULL
        REFERENCES pt.trainer_tier(id),
    DROP COLUMN level;

CREATE INDEX ix_trainer_profile_tier
    ON pt.trainer_profile(trainer_tier_id);

CREATE TABLE pt.package_plan_tier (
    package_plan_id BIGINT      PRIMARY KEY, -- logical ref -> membership.package_plan
    trainer_tier_id BIGINT      NOT NULL REFERENCES pt.trainer_tier(id),
    created_at      timestamptz NOT NULL DEFAULT now(),
    updated_at      timestamptz NOT NULL DEFAULT now()
);

CREATE TABLE pt.pt_session_pass (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code                  VARCHAR(40)  NOT NULL UNIQUE DEFAULT (
        'PTP-' || to_char(nextval('pt.pt_session_pass_code_seq'), 'FM000000')
    ),
    member_id             BIGINT       NOT NULL, -- logical ref -> member.member
    trainer_tier_scope_id BIGINT       NOT NULL REFERENCES pt.trainer_tier(id),
    total_sessions        INT          NOT NULL CHECK (total_sessions > 0),
    remaining_sessions    INT          NOT NULL
        CHECK (remaining_sessions BETWEEN 0 AND total_sessions),
    valid_from            timestamptz  NOT NULL,
    valid_to              timestamptz  NOT NULL CHECK (valid_to > valid_from),
    status                VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
        CHECK (status IN ('ACTIVE','USED_UP','EXPIRED','CANCELLED')),
    source_order_id       BIGINT       NOT NULL, -- logical ref -> payment.customer_order
    created_at            timestamptz  NOT NULL DEFAULT now(),
    updated_at            timestamptz  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_pt_session_pass_source_order_once
    ON pt.pt_session_pass(source_order_id);

CREATE INDEX ix_pt_session_pass_member_status
    ON pt.pt_session_pass(member_id, status, valid_to);

ALTER TABLE pt.pt_booking
    ADD COLUMN pt_session_pass_id BIGINT NOT NULL
        REFERENCES pt.pt_session_pass(id),
    ADD COLUMN trainer_tier_id BIGINT NOT NULL
        REFERENCES pt.trainer_tier(id),
    ADD COLUMN entitlement_restored_at timestamptz;

CREATE INDEX ix_pt_booking_pass_trainer
    ON pt.pt_booking(pt_session_pass_id, trainer_id);

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    ('PT_TIER_MANAGE', 'pt', 'Manage the global PT tier catalog and plan mappings')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'PT_TIER_MANAGE'),
          ('OPERATION_MANAGER', 'PT_TIER_MANAGE')
     ) AS grant_matrix(role_code, permission_code)
JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;

SELECT public.apply_updated_at_triggers();
