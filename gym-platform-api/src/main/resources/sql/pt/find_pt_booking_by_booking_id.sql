SELECT pt_booking.id,
       pt_booking.booking_id,
       pt_booking.trainer_id,
       trainer.code AS trainer_code,
       pt_booking.trainer_tier_id,
       tier.code AS trainer_tier_code,
       tier.name AS trainer_tier_name,
       pt_booking.pt_session_pass_id,
       session_pass.code AS pt_session_pass_code,
       session_pass.member_id,
       pt_booking.completed_by_trainer_at,
       pt_booking.entitlement_restored_at,
       pt_booking.created_at
FROM pt.pt_booking pt_booking
JOIN pt.trainer_profile trainer ON trainer.id = pt_booking.trainer_id
JOIN pt.trainer_tier tier ON tier.id = pt_booking.trainer_tier_id
JOIN pt.pt_session_pass session_pass ON session_pass.id = pt_booking.pt_session_pass_id
WHERE pt_booking.booking_id = :bookingId
