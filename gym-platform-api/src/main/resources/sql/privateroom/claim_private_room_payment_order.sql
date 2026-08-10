UPDATE privateroom.private_room_booking
SET payment_order_id = :orderId
WHERE booking_id = :bookingId
  AND paid_minutes > 0
  AND paid_extra_amount > 0
  AND payment_order_id IS NULL
