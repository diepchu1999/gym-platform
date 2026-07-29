INSERT INTO kyc.student_verification (
    member_id,
    school_name,
    student_card_image_key,
    status
) VALUES (
    :memberId,
    :schoolName,
    :studentCardImageKey,
    :status
)
RETURNING verification_code
