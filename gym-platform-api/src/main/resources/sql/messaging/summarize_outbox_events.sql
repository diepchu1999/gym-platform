SELECT count(*) FILTER (WHERE status = 'PENDING') AS pending_count,
       count(*) FILTER (
           WHERE status = 'PENDING' AND next_attempt_at <= :now
       ) AS due_count,
       count(*) FILTER (WHERE status = 'FAILED') AS failed_count,
       count(*) FILTER (WHERE status = 'PUBLISHED') AS published_count,
       min(occurred_at) FILTER (WHERE status = 'PENDING') AS oldest_pending_at
FROM messaging.outbox_event
