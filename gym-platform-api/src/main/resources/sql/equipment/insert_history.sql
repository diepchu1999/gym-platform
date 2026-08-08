INSERT INTO equipment.maintenance_history (
    equipment_id,
    ticket_id,
    action,
    note,
    cost,
    performed_by,
    performed_at
)
VALUES (
    :equipmentId,
    :ticketId,
    :action,
    :note,
    :cost,
    :performedBy,
    :performedAt
)
