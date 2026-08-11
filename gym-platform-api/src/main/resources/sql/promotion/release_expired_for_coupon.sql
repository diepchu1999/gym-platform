UPDATE promotion.coupon_redemption
SET status = 'RELEASED',
    released_at = :releasedAt
WHERE coupon_id = :couponId
  AND status = 'RESERVED'
  AND expires_at <= :releasedAt
