SELECT id, coupon_id, member_id, order_id, status, expires_at
FROM promotion.coupon_redemption
WHERE order_id = :orderId
  AND coupon_id = :couponId
