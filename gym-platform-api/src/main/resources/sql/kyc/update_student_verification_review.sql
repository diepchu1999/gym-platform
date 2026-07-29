UPDATE kyc.student_verification
SET status = :status,
    reviewed_by = :reviewedBy,
    reviewed_at = :reviewedAt,
    expired_at = :expiredAt
WHERE verification_code = :verificationCode
  AND status = :expectedStatus
