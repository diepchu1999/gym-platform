UPDATE member.member_profile
SET status = :status
WHERE id = :id
  AND status = :expectedStatus
