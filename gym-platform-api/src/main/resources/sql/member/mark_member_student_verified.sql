UPDATE member.member_profile
SET is_student = TRUE
WHERE id = :id
  AND is_student = FALSE
