INSERT INTO kyc.kyc_request (
    member_id,
    identity_type,
    identity_number_masked,
    identity_number_hash,
    front_image_key,
    back_image_key,
    status,
    submitted_at
) VALUES (
    :memberId,
    :identityType,
    :identityNumberMasked,
    :identityNumberHash,
    :frontImageKey,
    :backImageKey,
    :status,
    :submittedAt
)
RETURNING request_code
