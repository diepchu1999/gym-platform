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
       created_at
FROM messaging.outbox_event
WHERE event_id = :eventId
