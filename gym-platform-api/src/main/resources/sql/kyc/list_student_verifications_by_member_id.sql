SELECT
    id,
    verification_code,
    member_id,
    school_name,
    student_card_image_key,
    status,
    expired_at,
    reviewed_by,
    reviewed_at,
    created_at,
    updated_at
FROM kyc.student_verification
WHERE member_id = :memberId
ORDER BY created_at DESC, id DESC
