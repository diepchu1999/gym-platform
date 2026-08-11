UPDATE promotion.coupon_redemption
SET status = 'RELEASED',
    released_at = :releasedAt
WHERE order_id = :orderId
  AND status = 'RESERVED'
