-- P6.D1 massage catalog, weekly quota invariant, and permissions.

CREATE SEQUENCE massage.massage_service_code_seq;

ALTER TABLE massage.massage_service
    ALTER COLUMN code SET DEFAULT (
        'MSV-' || to_char(nextval('massage.massage_service_code_seq'), 'FM000000')
    );

CREATE SEQUENCE massage.massage_room_code_seq;

ALTER TABLE massage.massage_room
    ADD COLUMN code VARCHAR(40) NOT NULL DEFAULT (
        'MSR-' || to_char(nextval('massage.massage_room_code_seq'), 'FM000000')
    ),
    ALTER COLUMN room_id SET NOT NULL;

ALTER TABLE massage.massage_room
    ADD CONSTRAINT ux_massage_room_code UNIQUE (code),
    ADD CONSTRAINT ux_massage_room_physical_room UNIQUE (room_id);

CREATE INDEX ix_massage_room_branch_status
    ON massage.massage_room(branch_id, status, code);

ALTER TABLE massage.massage_weekly_usage
    ADD COLUMN total_free_count INT NOT NULL DEFAULT 0,
    DROP CONSTRAINT massage_weekly_usage_free_used_count_check,
    ADD CONSTRAINT ck_massage_weekly_usage_counts CHECK (
        total_free_count >= 0
        AND free_used_count >= 0
        AND free_used_count <= total_free_count
    );

ALTER TABLE massage.massage_booking
    ADD COLUMN weekly_usage_id BIGINT
        REFERENCES massage.massage_weekly_usage(id),
    ADD COLUMN free_quota_restored_at timestamptz,
    ADD COLUMN currency VARCHAR(3) NOT NULL DEFAULT 'VND',
    ADD CONSTRAINT ck_massage_booking_charge_mode CHECK (
        (
            free_quota_used
            AND weekly_usage_id IS NOT NULL
            AND paid_amount = 0
        )
        OR
        (
            NOT free_quota_used
            AND weekly_usage_id IS NULL
            AND paid_amount > 0
        )
    );

CREATE INDEX ix_massage_booking_weekly_usage
    ON massage.massage_booking(weekly_usage_id)
    WHERE weekly_usage_id IS NOT NULL;

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    ('MASSAGE_VIEW', 'massage', 'View massage catalog, availability, and calendars'),
    ('MASSAGE_SERVICE_MANAGE', 'massage', 'Manage the global massage-service catalog'),
    ('MASSAGE_SCHEDULE_MANAGE', 'massage', 'Manage massage rooms and staff availability'),
    ('MASSAGE_ATTENDANCE_MANAGE', 'massage', 'Manage massage attendance and lifecycle')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'MASSAGE_VIEW'),
          ('OPERATION_MANAGER', 'MASSAGE_VIEW'),
          ('BRANCH_MANAGER', 'MASSAGE_VIEW'),
          ('RECEPTIONIST', 'MASSAGE_VIEW'),
          ('CUSTOMER_CARE', 'MASSAGE_VIEW'),
          ('MASSAGE_STAFF', 'MASSAGE_VIEW'),
          ('SUPER_ADMIN', 'MASSAGE_SERVICE_MANAGE'),
          ('OPERATION_MANAGER', 'MASSAGE_SERVICE_MANAGE'),
          ('SUPER_ADMIN', 'MASSAGE_SCHEDULE_MANAGE'),
          ('OPERATION_MANAGER', 'MASSAGE_SCHEDULE_MANAGE'),
          ('BRANCH_MANAGER', 'MASSAGE_SCHEDULE_MANAGE'),
          ('SUPER_ADMIN', 'MASSAGE_ATTENDANCE_MANAGE'),
          ('OPERATION_MANAGER', 'MASSAGE_ATTENDANCE_MANAGE'),
          ('BRANCH_MANAGER', 'MASSAGE_ATTENDANCE_MANAGE'),
          ('RECEPTIONIST', 'MASSAGE_ATTENDANCE_MANAGE'),
          ('MASSAGE_STAFF', 'MASSAGE_ATTENDANCE_MANAGE')
     ) AS grant_matrix(role_code, permission_code)
JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;
