-- P8.E Notification: durable queue only. No sender/relay is introduced here.

CREATE SEQUENCE notification.notification_message_code_seq;

ALTER TABLE notification.notification_message
    ADD COLUMN message_code VARCHAR(30) NOT NULL UNIQUE DEFAULT (
        'NTF-' || to_char(
            nextval('notification.notification_message_code_seq'),
            'FM000000'
        )
    ),
    ADD COLUMN branch_id BIGINT NOT NULL,
    ADD COLUMN failed_at timestamptz,
    ADD COLUMN last_error TEXT,
    ADD COLUMN updated_at timestamptz NOT NULL DEFAULT now(),
    ALTER COLUMN template_code SET NOT NULL,
    ALTER COLUMN payload SET DEFAULT '{}'::jsonb,
    ALTER COLUMN payload SET NOT NULL,
    ALTER COLUMN scheduled_at SET DEFAULT now(),
    ALTER COLUMN scheduled_at SET NOT NULL,
    ADD CONSTRAINT ck_notification_template_code_non_blank
        CHECK (btrim(template_code) <> ''),
    ADD CONSTRAINT ck_notification_retry_count
        CHECK (retry_count >= 0),
    ADD CONSTRAINT ck_notification_delivery_lifecycle
        CHECK (
            (
                status = 'PENDING'
                AND sent_at IS NULL
                AND failed_at IS NULL
                AND last_error IS NULL
            )
            OR (
                status = 'SENT'
                AND sent_at IS NOT NULL
                AND failed_at IS NULL
                AND last_error IS NULL
            )
            OR (
                status = 'FAILED'
                AND sent_at IS NULL
                AND failed_at IS NOT NULL
                AND last_error IS NOT NULL
                AND btrim(last_error) <> ''
            )
        );

CREATE INDEX ix_notification_branch_status_schedule
    ON notification.notification_message(
        branch_id,
        status,
        scheduled_at,
        id
    );

INSERT INTO identity.rbac_permission (code, module, description)
VALUES ('NOTIFICATION_VIEW', 'notification', 'View branch notification queue')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'NOTIFICATION_VIEW'),
          ('OPERATION_MANAGER', 'NOTIFICATION_VIEW'),
          ('BRANCH_MANAGER', 'NOTIFICATION_VIEW'),
          ('CUSTOMER_CARE', 'NOTIFICATION_VIEW'),
          ('MARKETING_STAFF', 'NOTIFICATION_VIEW')
     ) AS grant_matrix(role_code, permission_code)
JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;

SELECT public.apply_updated_at_triggers();
