WITH claimed AS (
    UPDATE promotion.coupon_redemption
    SET status = 'CONSUMED',
        consumed_at = :consumedAt
    WHERE order_id = :orderId
      AND coupon_id = :couponId
      AND status = 'RESERVED'
      AND expires_at > :consumedAt
    RETURNING coupon_id
), updated_coupon AS (
    UPDATE promotion.coupon coupon
    SET used_count = used_count + 1
    FROM claimed
    WHERE coupon.id = claimed.coupon_id
      AND (coupon.usage_limit IS NULL OR coupon.used_count < coupon.usage_limit)
    RETURNING coupon.id
)
SELECT
    (SELECT count(*) FROM claimed)::int AS claimed_reservations,
    (SELECT count(*) FROM updated_coupon)::int AS updated_coupons
