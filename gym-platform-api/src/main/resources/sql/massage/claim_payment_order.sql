UPDATE massage.massage_booking
SET payment_order_id = :orderId
WHERE booking_id = :bookingId
  AND NOT free_quota_used
  AND paid_amount > 0
  AND weekly_usage_id IS NULL
  AND payment_order_id IS NULL
