WITH input AS (
    SELECT *
    FROM jsonb_to_recordset(CAST(:input AS jsonb)) AS value(
        "bookingId" BIGINT,
        "bookingCode" VARCHAR,
        "expectedStatus" VARCHAR,
        reason VARCHAR,
        resolution VARCHAR,
        "approvalStatus" VARCHAR,
        "restorationEligible" BOOLEAN,
        "refundEligible" BOOLEAN,
        "quotaRestorationEligible" BOOLEAN
    )
), aborted AS (
    UPDATE booking.booking booking_row
    SET status = 'ABORTED',
        version = booking_row.version + 1
    FROM input
    WHERE booking_row.id = input."bookingId"
      AND booking_row.booking_code = input."bookingCode"
      AND booking_row.status = input."expectedStatus"
      AND :occurredAt >= booking_row.start_time
      AND :occurredAt < booking_row.end_time
    RETURNING booking_row.id, booking_row.booking_code, booking_row.status
), released_slots AS (
    UPDATE booking.booking_resource_slot slot
    SET released_at = :occurredAt
    FROM aborted
    WHERE slot.booking_id = aborted.id
      AND slot.released_at IS NULL
    RETURNING slot.booking_id
), inserted AS (
    INSERT INTO booking.booking_interruption (
        booking_id,
        reason,
        resolution,
        approval_status,
        restoration_eligible,
        refund_eligible,
        quota_restoration_eligible,
        created_by_staff_id,
        occurred_at,
        source_group_incident_code
    )
    SELECT aborted.id,
           input.reason,
           input.resolution,
           input."approvalStatus",
           input."restorationEligible",
           input."refundEligible",
           input."quotaRestorationEligible",
           :createdByStaffId,
           :occurredAt,
           :sourceGroupIncidentCode
    FROM aborted
    JOIN input ON input."bookingId" = aborted.id
    RETURNING booking_id, interruption_code, created_at, resolution, approval_status
), inserted_events AS (
    INSERT INTO booking.booking_event (
        booking_id,
        event_type,
        actor_type,
        actor_id,
        note
    )
    SELECT inserted.booking_id,
           'ABORTED',
           'STAFF',
           :createdByStaffId,
           'Session aborted; interruption=' || inserted.interruption_code
               || '; sourceGroupIncident=' || :sourceGroupIncidentCode
               || '; resolution=' || inserted.resolution
               || '; approvalStatus=' || inserted.approval_status
    FROM inserted
    RETURNING booking_id
)
SELECT inserted.booking_id,
       aborted.booking_code,
       aborted.status,
       inserted.interruption_code,
       inserted.created_at
FROM inserted
JOIN aborted ON aborted.id = inserted.booking_id
ORDER BY inserted.booking_id
