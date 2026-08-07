UPDATE pt.pt_booking
SET completed_by_trainer_at = :completedAt
WHERE booking_id = :bookingId
  AND completed_by_trainer_at IS NULL
