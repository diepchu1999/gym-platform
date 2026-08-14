WITH completed AS (
    UPDATE booking.booking
    SET status = 'COMPLETED',
        version = version + 1
    WHERE booking_code IN (:bookingCodes)
      AND booking_type = :bookingType
      AND status = 'CHECKED_IN'
    RETURNING id
), recorded_events AS (
    INSERT INTO booking.booking_event (
        booking_id,
        event_type,
        actor_type,
        actor_id,
        note
    )
    SELECT id,
           'COMPLETED',
           'STAFF',
           :staffActorId,
           'Group class session completed'
    FROM completed
)
SELECT count(*)
FROM completed
