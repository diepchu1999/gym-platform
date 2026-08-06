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
       cancelled_by,
       cancellation_reason,
       customer_confirmation_deadline,
       no_show_at,
       created_at,
       updated_at
FROM booking.booking
WHERE booking_code = :bookingCode
