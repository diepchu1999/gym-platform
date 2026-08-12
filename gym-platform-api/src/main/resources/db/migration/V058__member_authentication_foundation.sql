-- P10.1 Member authentication foundation.
-- Member phone is also the Keycloak username, so the database stores one canonical local form.

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM member.member_profile
        WHERE phone !~ '^0[0-9]{9,10}$'
    ) THEN
        RAISE EXCEPTION
            'V058 cannot enforce canonical member phone: normalize existing values to 0xxxxxxxxx first';
    END IF;
END
$$;

ALTER TABLE member.member_profile
    ADD CONSTRAINT ck_member_phone_canonical
    CHECK (phone ~ '^0[0-9]{9,10}$');

INSERT INTO identity.rbac_permission (code, module, description)
VALUES ('MEMBER_ACCOUNT_PROVISION', 'member', 'Provision or re-invite a member login account')
ON CONFLICT (code) DO NOTHING;

WITH grants(role_code, permission_code) AS (
    VALUES
        ('SUPER_ADMIN', 'MEMBER_ACCOUNT_PROVISION'),
        ('OPERATION_MANAGER', 'MEMBER_ACCOUNT_PROVISION'),
        ('BRANCH_MANAGER', 'MEMBER_ACCOUNT_PROVISION'),
        ('RECEPTIONIST', 'MEMBER_ACCOUNT_PROVISION')
)
INSERT INTO identity.rbac_role_permission (role_id, permission_id)
SELECT role.id, permission.id
FROM grants
JOIN identity.rbac_role role ON role.code = grants.role_code
JOIN identity.rbac_permission permission ON permission.code = grants.permission_code
ON CONFLICT DO NOTHING;
