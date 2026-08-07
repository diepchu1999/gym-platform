INSERT INTO groupclass.class_booking (
    booking_id,
    class_session_id,
    member_id,
    class_pass_id
) VALUES (
    :bookingId,
    :classSessionId,
    :memberId,
    :classPassId
)
RETURNING id, created_at
