SELECT
    pt_booking.booking_id,
    trainer.code AS trainer_code,
    tier.code AS trainer_tier_code,
    tier.name AS trainer_tier_name
FROM pt.pt_booking pt_booking
JOIN pt.trainer_profile trainer ON trainer.id = pt_booking.trainer_id
JOIN pt.trainer_tier tier ON tier.id = pt_booking.trainer_tier_id
WHERE pt_booking.booking_id IN (:bookingIds)
