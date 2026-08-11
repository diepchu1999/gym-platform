-- P9 cutover: historical PENDING events predate the relay and must not be dispatched.
-- Replaying them after deployment could send stale notifications for old test/production data.
UPDATE messaging.outbox_event
SET status = 'PUBLISHED',
    published_at = COALESCE(published_at, now())
WHERE status = 'PENDING';

ALTER TABLE messaging.outbox_event
    ADD COLUMN next_attempt_at timestamptz NOT NULL DEFAULT now(),
    ADD COLUMN last_attempt_at timestamptz,
    ADD COLUMN failed_at timestamptz,
    ADD COLUMN last_error TEXT,
    ADD CONSTRAINT ck_outbox_retry_count_non_negative
        CHECK (retry_count >= 0),
    ADD CONSTRAINT ck_outbox_delivery_lifecycle
        CHECK (
            (
                status = 'PENDING'
                AND published_at IS NULL
                AND failed_at IS NULL
            )
            OR (
                status = 'PUBLISHED'
                AND published_at IS NOT NULL
                AND failed_at IS NULL
                AND last_error IS NULL
            )
            OR (
                status = 'FAILED'
                AND published_at IS NULL
                AND failed_at IS NOT NULL
                AND last_error IS NOT NULL
                AND btrim(last_error) <> ''
            )
        );

DROP INDEX messaging.ix_outbox_status;

CREATE INDEX ix_outbox_pending_dispatch
    ON messaging.outbox_event(next_attempt_at, occurred_at, id)
    WHERE status = 'PENDING';

CREATE INDEX ix_outbox_aggregate_delivery_order
    ON messaging.outbox_event(
        aggregate_type,
        aggregate_id,
        occurred_at,
        id,
        status
    );

INSERT INTO identity.rbac_permission (code, module, description)
VALUES
    ('OUTBOX_VIEW', 'messaging', 'View outbox relay status and failures'),
    ('OUTBOX_RETRY', 'messaging', 'Retry failed outbox events')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'OUTBOX_VIEW'),
          ('OPERATION_MANAGER', 'OUTBOX_VIEW'),
          ('SUPER_ADMIN', 'OUTBOX_RETRY')
     ) AS grant_matrix(role_code, permission_code)
JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;

-- V005 only covered permissions that existed at that point in time.
INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM identity.rbac_role role
CROSS JOIN identity.rbac_permission permission
WHERE role.code = 'SUPER_ADMIN'
ON CONFLICT (role_id, permission_id) DO NOTHING;
