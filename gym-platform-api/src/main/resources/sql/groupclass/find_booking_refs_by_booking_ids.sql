SELECT
    class_booking.booking_id,
    session.code AS session_code,
    class_type.code AS class_type_code,
    class_type.name AS class_type_name
FROM groupclass.class_booking class_booking
JOIN groupclass.class_session session ON session.id = class_booking.class_session_id
JOIN groupclass.class_type class_type ON class_type.id = session.class_type_id
WHERE class_booking.booking_id IN (:bookingIds)
