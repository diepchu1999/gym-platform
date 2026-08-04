INSERT INTO messaging.outbox_event (
    aggregate_type,
    aggregate_id,
    event_type,
    payload
)
VALUES (
    :aggregateType,
    :aggregateId,
    :eventType,
    CAST(:payload AS JSONB)
)
