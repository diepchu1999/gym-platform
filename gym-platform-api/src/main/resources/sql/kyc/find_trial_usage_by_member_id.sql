SELECT
    id,
    member_id,
    identity_number_hash,
    trial_started_at,
    trial_ended_at,
    status,
    created_at,
    updated_at
FROM kyc.trial_usage
WHERE member_id = :memberId
