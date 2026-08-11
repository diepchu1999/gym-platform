UPDATE messaging.outbox_event
SET retry_count = retry_count + 1,
    last_attempt_at = :failedAt,
    last_error = :lastError,
    status = CASE
        WHEN :permanent OR retry_count + 1 >= :maxAttempts THEN 'FAILED'
        ELSE 'PENDING'
    END,
    failed_at = CASE
        WHEN :permanent OR retry_count + 1 >= :maxAttempts THEN :failedAt
        ELSE NULL
    END,
    next_attempt_at = CASE
        WHEN :permanent OR retry_count + 1 >= :maxAttempts THEN next_attempt_at
        ELSE :failedAt + make_interval(
            secs => LEAST(
                :maxBackoffSeconds,
                :initialBackoffSeconds * power(2, retry_count)
            )
        )
    END
WHERE event_id = :eventId
  AND status = 'PENDING'
RETURNING status, retry_count, next_attempt_at
