SELECT
    id,
    request_code,
    member_id,
    identity_type,
    identity_number_masked,
    identity_number_hash,
    front_image_key,
    back_image_key,
    status,
    submitted_at,
    reviewed_by,
    reviewed_at,
    rejection_reason,
    created_at,
    updated_at
FROM kyc.kyc_request
WHERE member_id = :memberId
  AND status = 'APPROVED'
ORDER BY reviewed_at DESC
LIMIT 1
