UPDATE checkin.checkin_token
SET status = 'USED',
    used_at = :usedAt
WHERE nonce = :nonce
  AND status = 'ACTIVE'
  AND expires_at > :usedAt
