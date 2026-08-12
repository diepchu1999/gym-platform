SELECT id,
       booking_code,
       booking_type,
       member_id,
       branch_id,
       start_time,
       end_time,
       status,
       payment_status,
       used_quota_type,
       used_quota_amount,
       customer_confirmation_deadline,
       no_show_at,
       version
FROM booking.booking
WHERE id IN (:bookingIds)
ORDER BY id
FOR UPDATE
