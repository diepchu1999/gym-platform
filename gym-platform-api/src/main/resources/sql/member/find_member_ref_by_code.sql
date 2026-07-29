SELECT
    id,
    code,
    full_name,
    phone,
    home_branch_id,
    status
FROM member.member_profile
WHERE code = :code
