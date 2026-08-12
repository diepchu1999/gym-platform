INSERT INTO groupclass.class_session_incident (
    class_session_id,
    branch_id,
    reason,
    created_by_staff_id,
    occurred_at
) VALUES (
    :sessionId,
    :branchId,
    :reason,
    :staffId,
    :occurredAt
)
ON CONFLICT (class_session_id) DO NOTHING
RETURNING id, incident_code
