-- Receptionists handle member profile and KYC submission at the front desk.
-- Sensitive status changes remain restricted to Operation/Branch Managers.

INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM (VALUES
          ('RECEPTIONIST', 'MEMBER_MANAGE')
     ) AS grant_matrix(role_code, permission_code)
         JOIN identity.rbac_role role ON role.code = grant_matrix.role_code
         JOIN identity.rbac_permission permission ON permission.code = grant_matrix.permission_code
ON CONFLICT (role_id, permission_id) DO NOTHING;
