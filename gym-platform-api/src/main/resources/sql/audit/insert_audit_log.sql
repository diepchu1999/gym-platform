INSERT INTO audit.audit_log (
    actor_type,
    actor_id,
    actor_code,
    action,
    entity_type,
    entity_id,
    entity_code,
    branch_id,
    before_data,
    after_data,
    ip_address
)
VALUES (
    :actorType,
    :actorId,
    :actorCode,
    :action,
    :entityType,
    :entityId,
    :entityCode,
    :branchId,
    CAST(:beforeData AS JSONB),
    CAST(:afterData AS JSONB),
    :ipAddress
)
