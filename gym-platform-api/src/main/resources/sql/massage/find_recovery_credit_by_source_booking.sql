SELECT id,
       credit_code,
       member_id,
       source_booking_id,
       source_interruption_code,
       source_vip_membership_id,
       source_vip_valid_to,
       granted_at,
       expires_at,
       consumed_by_booking_id,
       consumed_at
FROM massage.massage_recovery_credit
WHERE source_booking_id = :bookingId
