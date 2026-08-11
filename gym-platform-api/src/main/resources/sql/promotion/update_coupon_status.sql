UPDATE promotion.coupon
SET status = :target
WHERE id = :id
  AND status = :expected
