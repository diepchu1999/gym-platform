WITH candidate AS (
    SELECT id
    FROM massage.massage_recovery_credit
    WHERE member_id = :memberId
      AND consumed_at IS NULL
      AND expires_at > :eligibleAt
    ORDER BY expires_at, id
    LIMIT 1
    FOR UPDATE SKIP LOCKED
)
UPDATE massage.massage_recovery_credit credit
SET consumed_by_booking_id = :bookingId,
    consumed_at = :consumedAt
FROM candidate
WHERE credit.id = candidate.id
  AND credit.consumed_at IS NULL
RETURNING credit.id,
          credit.credit_code,
          credit.source_vip_membership_id,
          credit.source_vip_valid_to
