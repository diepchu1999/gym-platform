UPDATE member.member_profile
SET user_account_id = :userAccountId
WHERE id = :memberId
  AND (user_account_id IS NULL OR user_account_id = :userAccountId)
  AND NOT EXISTS (
      SELECT 1
      FROM member.member_profile linked
      WHERE linked.user_account_id = :userAccountId
        AND linked.id <> :memberId
  )
