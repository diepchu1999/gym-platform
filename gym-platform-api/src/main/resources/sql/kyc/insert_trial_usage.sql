INSERT INTO kyc.trial_usage (
    member_id,
    identity_number_hash,
    trial_started_at,
    trial_ended_at,
    status
) VALUES (
    :memberId,
    :identityNumberHash,
    :trialStartedAt,
    :trialEndedAt,
    :status
)
RETURNING id
