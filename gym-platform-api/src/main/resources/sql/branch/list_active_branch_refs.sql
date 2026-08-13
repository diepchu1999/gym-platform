SELECT
    id,
    code,
    name,
    true AS active
FROM branch.branch_branch
WHERE status = 'ACTIVE'
ORDER BY name ASC, code ASC
