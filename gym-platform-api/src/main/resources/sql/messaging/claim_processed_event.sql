INSERT INTO messaging.processed_event (
    consumer_name,
    event_id,
    processed_at
)
VALUES (
    :consumerName,
    :eventId,
    :processedAt
)
ON CONFLICT (consumer_name, event_id) DO NOTHING
RETURNING id
