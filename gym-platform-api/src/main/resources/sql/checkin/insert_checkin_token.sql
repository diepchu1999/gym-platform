INSERT INTO checkin.checkin_token (
    member_id,
    nonce,
    expires_at,
    status
) VALUES (
    :memberId,
    :nonce,
    :expiresAt,
    :status
)
