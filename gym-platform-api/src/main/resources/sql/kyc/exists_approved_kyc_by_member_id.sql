SELECT EXISTS (
    SELECT 1
    FROM kyc.kyc_request
    WHERE member_id = :memberId
      AND status = 'APPROVED'
)
