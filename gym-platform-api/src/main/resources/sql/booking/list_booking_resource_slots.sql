SELECT booking_id,
       resource_type,
       resource_id,
       start_time,
       end_time,
       released_at
FROM booking.booking_resource_slot
WHERE booking_id IN (:bookingIds)
ORDER BY booking_id, resource_type, resource_id
