INSERT INTO booking.booking_event (
    booking_id,
    event_type,
    actor_type,
    actor_id,
    note
) VALUES (
    :bookingId,
    :eventType,
    :actorType,
    :actorId,
    :note
)
