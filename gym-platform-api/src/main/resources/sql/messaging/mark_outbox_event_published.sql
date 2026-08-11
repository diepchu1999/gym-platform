UPDATE messaging.outbox_event
SET status = 'PUBLISHED',
    published_at = :publishedAt,
    last_attempt_at = :publishedAt,
    failed_at = NULL,
    last_error = NULL
WHERE event_id = :eventId
  AND status = 'PENDING'
