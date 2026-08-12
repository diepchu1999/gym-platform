WITH grouped AS (
    SELECT interruption.source_group_incident_code AS incident_code,
           booking.branch_id,
           CASE
               WHEN bool_and(interruption.approval_status = 'APPROVED') THEN 'APPROVED'
               WHEN bool_and(interruption.approval_status = 'REJECTED') THEN 'REJECTED'
               WHEN bool_and(interruption.approval_status = 'PENDING_APPROVAL')
                   THEN 'PENDING_APPROVAL'
               ELSE 'MIXED'
           END AS approval_status,
           count(*)::int AS affected_bookings,
           count(*) FILTER (
               WHERE interruption.approval_status = 'PENDING_APPROVAL'
           )::int AS pending_bookings,
           min(interruption.occurred_at) AS occurred_at
    FROM booking.booking_interruption interruption
    JOIN booking.booking booking ON booking.id = interruption.booking_id
    WHERE interruption.source_group_incident_code IS NOT NULL
      AND booking.branch_id = :branchId
    GROUP BY interruption.source_group_incident_code, booking.branch_id
), filtered AS (
    SELECT grouped.*
    FROM grouped
    WHERE :approvalStatus IS NULL OR grouped.approval_status = :approvalStatus
)
SELECT filtered.*,
       count(*) OVER() AS total_count
FROM filtered
ORDER BY occurred_at, incident_code
LIMIT :size OFFSET :offset
