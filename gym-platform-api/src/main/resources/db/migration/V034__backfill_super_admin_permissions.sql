-- SUPER_ADMIN must own every permission in the catalog. V005 only covered the
-- permissions that existed when that migration ran.

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM identity.rbac_role role
CROSS JOIN identity.rbac_permission permission
WHERE role.code = 'SUPER_ADMIN'
ON CONFLICT (role_id, permission_id) DO NOTHING;
