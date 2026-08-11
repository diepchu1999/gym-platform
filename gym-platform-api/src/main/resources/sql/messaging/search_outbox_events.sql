SELECT id,
       event_id,
       aggregate_type,
       aggregate_id,
       event_type,
       CASE
           WHEN jsonb_typeof(payload -> 'eventVersion') = 'number'
               THEN (payload ->> 'eventVersion')::integer
           ELSE NULL
       END AS event_version,
       status,
       occurred_at,
       published_at,
       retry_count,
       next_attempt_at,
       last_attempt_at,
       failed_at,
       last_error,
       created_at,
       count(*) OVER () AS total_count
FROM messaging.outbox_event
WHERE (:status IS NULL OR status = :status)
  AND (:aggregateType IS NULL OR aggregate_type = :aggregateType)
  AND (:eventType IS NULL OR event_type = :eventType)
  AND (:occurredFrom IS NULL OR occurred_at >= :occurredFrom)
  AND (:occurredTo IS NULL OR occurred_at <= :occurredTo)
ORDER BY occurred_at DESC, id DESC
LIMIT :limit OFFSET :offset
