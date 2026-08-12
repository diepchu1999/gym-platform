UPDATE member.member_profile
SET status = 'ACTIVE'
WHERE code = :code
  AND status IN ('INACTIVE', 'SUSPENDED')
