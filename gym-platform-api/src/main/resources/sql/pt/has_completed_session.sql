SELECT EXISTS (
    SELECT 1
    FROM pt.pt_booking
    WHERE pt_session_pass_id = :passId
      AND trainer_id = :trainerId
      AND completed_by_trainer_at IS NOT NULL
)
