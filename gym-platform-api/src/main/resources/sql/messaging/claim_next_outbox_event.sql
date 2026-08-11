SELECT e.event_id,
       e.aggregate_type,
       e.aggregate_id,
       e.event_type,
       e.payload::text AS payload,
       e.occurred_at
FROM messaging.outbox_event e
WHERE e.status = 'PENDING'
  AND e.next_attempt_at <= :now
  AND NOT EXISTS (
      SELECT 1
      FROM messaging.outbox_event earlier
      WHERE earlier.aggregate_type = e.aggregate_type
        AND earlier.aggregate_id = e.aggregate_id
        AND (earlier.occurred_at, earlier.id) < (e.occurred_at, e.id)
        AND earlier.status IN ('PENDING', 'FAILED')
  )
ORDER BY e.occurred_at, e.id
LIMIT 1
FOR UPDATE OF e SKIP LOCKED
