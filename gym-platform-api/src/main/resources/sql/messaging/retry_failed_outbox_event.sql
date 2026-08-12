UPDATE messaging.outbox_event
SET status = 'PENDING',
    published_at = NULL,
    retry_count = 0,
    next_attempt_at = :nextAttemptAt,
    failed_at = NULL,
    last_error = NULL
WHERE event_id = :eventId
  AND status = 'FAILED'
