SELECT
    id,
    member_id,
    nonce,
    expires_at,
    status
FROM checkin.checkin_token
WHERE nonce = :nonce
