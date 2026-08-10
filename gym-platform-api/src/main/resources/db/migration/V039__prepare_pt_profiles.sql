-- P6.B1 PT profile and availability management preparation.

CREATE SEQUENCE pt.trainer_profile_code_seq;

ALTER TABLE pt.trainer_profile
    ADD COLUMN code VARCHAR(40) NOT NULL UNIQUE DEFAULT (
        'PTR-' || to_char(nextval('pt.trainer_profile_code_seq'), 'FM000000')
    );

CREATE INDEX ix_trainer_profile_branch_status
    ON pt.trainer_profile(branch_id, status, code);

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    ('PT_VIEW', 'pt', 'View PT profiles and availability'),
    ('PT_PROFILE_MANAGE', 'pt', 'Manage PT profiles'),
    ('PT_SCHEDULE_MANAGE', 'pt', 'Manage PT availability schedules')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('SUPER_ADMIN', 'PT_VIEW'),
          ('OPERATION_MANAGER', 'PT_VIEW'),
          ('BRANCH_MANAGER', 'PT_VIEW'),
          ('RECEPTIONIST', 'PT_VIEW'),
          ('CUSTOMER_CARE', 'PT_VIEW'),

          ('SUPER_ADMIN', 'PT_PROFILE_MANAGE'),
          ('OPERATION_MANAGER', 'PT_PROFILE_MANAGE'),
          ('BRANCH_MANAGER', 'PT_PROFILE_MANAGE'),

          ('SUPER_ADMIN', 'PT_SCHEDULE_MANAGE'),
          ('OPERATION_MANAGER', 'PT_SCHEDULE_MANAGE'),
          ('BRANCH_MANAGER', 'PT_SCHEDULE_MANAGE')
     ) AS grant_matrix(role_code, permission_code)
JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;
