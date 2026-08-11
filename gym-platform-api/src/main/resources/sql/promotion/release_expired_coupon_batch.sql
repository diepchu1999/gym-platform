WITH candidates AS (
    SELECT id
    FROM promotion.coupon_redemption
    WHERE status = 'RESERVED'
      AND expires_at <= :releasedAt
    ORDER BY expires_at, id
    FOR UPDATE SKIP LOCKED
    LIMIT :batchSize
), released AS (
    UPDATE promotion.coupon_redemption redemption
    SET status = 'RELEASED',
        released_at = :releasedAt
    FROM candidates
    WHERE redemption.id = candidates.id
      AND redemption.status = 'RESERVED'
      AND redemption.expires_at <= :releasedAt
    RETURNING redemption.id
)
SELECT count(*)::int
FROM released
