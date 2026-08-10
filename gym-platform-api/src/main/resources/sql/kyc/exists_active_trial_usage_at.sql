SELECT EXISTS (
    SELECT 1
    FROM kyc.trial_usage
    WHERE member_id = :memberId
      AND status = 'ACTIVE'
      AND trial_started_at <= :at
      AND trial_ended_at > :at
)
