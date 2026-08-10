SELECT id,
       booking_id,
       private_room_id,
       member_id,
       private_room_quota_id,
       duration_minutes,
       quota_minutes,
       paid_minutes,
       paid_extra_amount,
       hourly_price_snapshot,
       currency,
       payment_hold_expires_at,
       payment_order_id,
       quota_restored_at,
       created_at
FROM privateroom.private_room_booking
WHERE booking_id = :bookingId
