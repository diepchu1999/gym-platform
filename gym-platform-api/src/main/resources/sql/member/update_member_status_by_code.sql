UPDATE member.member_profile
SET status = :status
WHERE code = :code
  AND status = :expectedStatus
