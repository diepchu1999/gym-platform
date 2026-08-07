UPDATE pt.pt_booking
SET trainer_id = :replacementTrainerId,
    trainer_tier_id = :replacementTrainerTierId
WHERE booking_id = :bookingId
  AND trainer_id = :expectedTrainerId
  AND completed_by_trainer_at IS NULL
