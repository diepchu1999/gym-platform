\set ON_ERROR_STOP on

SELECT count(owned.booking_id) AS booking_count,
       count(owned.payment_order_id) AS payment_order_links,
       COALESCE(max(usage.free_used_count), 0) AS free_used_count
FROM member.member_profile member
LEFT JOIN booking.booking booking_row ON booking_row.member_id = member.id
LEFT JOIN massage.massage_booking owned ON owned.booking_id = booking_row.id
LEFT JOIN massage.massage_weekly_usage usage
  ON usage.member_id = member.id
 AND usage.week_start_date = date_trunc(
         'week',
         (now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
     )::date + 7
WHERE member.code = 'MEM-MSG-D3-VIP-PAID';
