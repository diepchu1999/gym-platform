SELECT
    id,
    code,
    name,
    CASE WHEN status = 'ACTIVE' THEN true ELSE false END AS active
FROM branch.branch_branch
WHERE code = :code
