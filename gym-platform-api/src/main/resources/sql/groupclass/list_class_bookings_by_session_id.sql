SELECT
    class_booking.id,
    class_booking.booking_id,
    class_booking.class_session_id,
    class_session.code AS session_code,
    class_booking.member_id,
    class_booking.class_pass_id,
    class_pass.code AS class_pass_code,
    class_booking.entitlement_restored_at,
    class_booking.created_at
FROM groupclass.class_booking class_booking
JOIN groupclass.class_session class_session
  ON class_session.id = class_booking.class_session_id
LEFT JOIN groupclass.class_pass class_pass
  ON class_pass.id = class_booking.class_pass_id
WHERE class_booking.class_session_id = :sessionId
ORDER BY class_booking.created_at, class_booking.id
