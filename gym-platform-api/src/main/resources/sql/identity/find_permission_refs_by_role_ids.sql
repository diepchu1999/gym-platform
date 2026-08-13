SELECT
    rp.role_id,
    permission.code AS permission_code
FROM identity.rbac_role_permission rp
JOIN identity.rbac_permission permission ON permission.id = rp.permission_id
WHERE rp.role_id IN (:roleIds)
ORDER BY rp.role_id ASC, permission.code ASC
