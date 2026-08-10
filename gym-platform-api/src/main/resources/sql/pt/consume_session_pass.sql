UPDATE pt.pt_session_pass session_pass
SET remaining_sessions = remaining_sessions - 1,
    status = CASE
        WHEN remaining_sessions = 1 THEN 'USED_UP'
        ELSE status
    END
WHERE session_pass.id = :passId
  AND session_pass.member_id = :memberId
  AND session_pass.status = 'ACTIVE'
  AND session_pass.remaining_sessions > 0
  AND session_pass.valid_from <= :consumedAt
  AND session_pass.valid_to > :consumedAt
  AND (
      session_pass.trainer_tier_scope_id = :trainerTierId
      OR EXISTS (
          SELECT 1
          FROM pt.pt_booking booking_history
          WHERE booking_history.pt_session_pass_id = session_pass.id
            AND booking_history.trainer_id = :trainerId
            AND booking_history.completed_by_trainer_at IS NOT NULL
      )
  )
