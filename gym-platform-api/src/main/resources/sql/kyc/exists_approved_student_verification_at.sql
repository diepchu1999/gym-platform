SELECT EXISTS (
    SELECT 1
    FROM kyc.student_verification
    WHERE member_id = :memberId
      AND status = 'APPROVED'
      AND (expired_at IS NULL OR expired_at > :at)
)
