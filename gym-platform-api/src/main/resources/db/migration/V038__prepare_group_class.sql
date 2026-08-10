-- P6.A Group Class preparation.

CREATE SEQUENCE groupclass.class_type_code_seq;
CREATE SEQUENCE groupclass.class_session_code_seq;
CREATE SEQUENCE groupclass.class_pass_code_seq;

ALTER TABLE groupclass.class_type
    ALTER COLUMN code SET DEFAULT (
        'GCT-' || to_char(nextval('groupclass.class_type_code_seq'), 'FM000000')
    );

ALTER TABLE groupclass.class_session
    ADD COLUMN code VARCHAR(40) NOT NULL UNIQUE DEFAULT (
        'GCS-' || to_char(nextval('groupclass.class_session_code_seq'), 'FM000000')
    );

ALTER TABLE groupclass.class_pass
    ALTER COLUMN code SET DEFAULT (
        'GCP-' || to_char(nextval('groupclass.class_pass_code_seq'), 'FM000000')
    );

ALTER TABLE groupclass.class_booking
    DROP COLUMN attendance_status,
    ADD COLUMN entitlement_restored_at timestamptz;

CREATE UNIQUE INDEX ux_class_trial_entitlement_active
    ON groupclass.class_booking(member_id)
    WHERE class_pass_id IS NULL AND entitlement_restored_at IS NULL;

CREATE UNIQUE INDEX ux_class_pass_source_order_once
    ON groupclass.class_pass(source_order_id)
    WHERE source_order_id IS NOT NULL;

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    ('CLASS_VIEW', 'groupclass', 'View class types and class schedules'),
    ('CLASS_SCHEDULE_MANAGE', 'groupclass', 'Manage class types and class schedules'),
    ('CLASS_ATTENDANCE_MANAGE', 'groupclass', 'Manage group class attendance')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'CLASS_VIEW'),
          ('OPERATION_MANAGER', 'CLASS_VIEW'),
          ('BRANCH_MANAGER', 'CLASS_VIEW'),
          ('RECEPTIONIST', 'CLASS_VIEW'),
          ('CUSTOMER_CARE', 'CLASS_VIEW'),
          ('CLASS_INSTRUCTOR', 'CLASS_VIEW'),

          ('SUPER_ADMIN', 'CLASS_SCHEDULE_MANAGE'),
          ('OPERATION_MANAGER', 'CLASS_SCHEDULE_MANAGE'),
          ('BRANCH_MANAGER', 'CLASS_SCHEDULE_MANAGE'),

          ('SUPER_ADMIN', 'CLASS_ATTENDANCE_MANAGE'),
          ('OPERATION_MANAGER', 'CLASS_ATTENDANCE_MANAGE'),
          ('BRANCH_MANAGER', 'CLASS_ATTENDANCE_MANAGE'),
          ('RECEPTIONIST', 'CLASS_ATTENDANCE_MANAGE'),
          ('CLASS_INSTRUCTOR', 'CLASS_ATTENDANCE_MANAGE')
     ) AS grant_matrix(role_code, permission_code)
JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;

