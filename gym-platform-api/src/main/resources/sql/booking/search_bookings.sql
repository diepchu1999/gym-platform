SELECT booking_row.id,
       booking_row.booking_code,
       booking_row.booking_type,
       booking_row.member_id,
       booking_row.branch_id,
       booking_row.start_time,
       booking_row.end_time,
       booking_row.status,
       booking_row.payment_status,
       hold_row.expires_at AS hold_expires_at,
       booking_row.created_at,
       count(*) OVER() AS total_count
FROM booking.booking booking_row
LEFT JOIN booking.booking_hold hold_row ON hold_row.booking_id = booking_row.id
WHERE booking_row.branch_id = :branchId
  AND (:memberId IS NULL OR booking_row.member_id = :memberId)
  AND (:bookingType IS NULL OR booking_row.booking_type = :bookingType)
  AND (:status IS NULL OR booking_row.status = :status)
  AND (
      CAST(:fromTime AS timestamptz) IS NULL
      OR booking_row.end_time > CAST(:fromTime AS timestamptz)
  )
  AND (
      CAST(:toTime AS timestamptz) IS NULL
      OR booking_row.start_time < CAST(:toTime AS timestamptz)
  )
  AND (
      :resourceType IS NULL
      OR EXISTS (
          SELECT 1
          FROM booking.booking_resource_slot slot
          WHERE slot.booking_id = booking_row.id
            AND slot.resource_type = :resourceType
            AND slot.resource_id = :resourceId
      )
  )
ORDER BY booking_row.start_time DESC, booking_row.id DESC
LIMIT :size OFFSET :offset
