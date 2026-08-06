INSERT INTO booking.booking_resource_slot (
    booking_id,
    resource_type,
    resource_id,
    start_time,
    end_time
) VALUES (
    :bookingId,
    :resourceType,
    :resourceId,
    :startTime,
    :endTime
)
