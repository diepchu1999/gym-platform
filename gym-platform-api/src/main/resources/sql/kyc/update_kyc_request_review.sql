UPDATE kyc.kyc_request
SET status = :status,
    reviewed_by = :reviewedBy,
    reviewed_at = :reviewedAt,
    rejection_reason = :rejectionReason
WHERE request_code = :requestCode
  AND status = :expectedStatus
