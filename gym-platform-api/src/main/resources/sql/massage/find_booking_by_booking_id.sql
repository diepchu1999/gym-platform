SELECT id,
       booking_id,
       massage_service_id,
       massage_room_id,
       massage_staff_id,
       free_quota_used,
       paid_amount,
       weekly_usage_id,
       free_quota_restored_at,
       payment_order_id,
       recovery_credit_id,
       source_vip_membership_id,
       source_vip_valid_to,
       currency,
       created_at
FROM massage.massage_booking
WHERE booking_id = :bookingId
