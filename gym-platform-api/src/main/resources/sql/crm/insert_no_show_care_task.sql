INSERT INTO crm.crm_care_task (
    branch_id,
    member_id,
    task_type,
    related_booking_id,
    related_booking_code,
    source_event_id,
    assigned_to,
    due_at,
    note
)
VALUES (
    :branchId,
    :memberId,
    'NO_SHOW_CALL',
    :bookingId,
    :bookingCode,
    :sourceEventId,
    NULL,
    :dueAt,
    'Automatically created from BookingNoShowRecorded'
)
ON CONFLICT DO NOTHING
RETURNING id, task_code AS code
