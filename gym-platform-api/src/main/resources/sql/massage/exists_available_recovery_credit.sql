SELECT EXISTS (
    SELECT 1
    FROM massage.massage_recovery_credit
    WHERE member_id = :memberId
      AND consumed_at IS NULL
      AND expires_at > :at
)
