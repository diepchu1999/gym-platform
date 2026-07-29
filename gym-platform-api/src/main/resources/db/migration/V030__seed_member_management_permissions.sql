-- Separate routine member profile maintenance from sensitive member status changes.

INSERT INTO identity.rbac_permission (code, module, description) VALUES
    ('MEMBER_MANAGE',        'member', 'Update member profile'),
    ('MEMBER_STATUS_MANAGE', 'member', 'Change member lifecycle status')
ON CONFLICT (code) DO NOTHING;

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('OPERATION_MANAGER', 'MEMBER_MANAGE'),
          ('BRANCH_MANAGER', 'MEMBER_MANAGE'),
          ('CUSTOMER_CARE', 'MEMBER_MANAGE'),
          ('OPERATION_MANAGER', 'MEMBER_STATUS_MANAGE'),
          ('BRANCH_MANAGER', 'MEMBER_STATUS_MANAGE')
     ) AS grant_matrix(role_code, permission_code)
         JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
         JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;
