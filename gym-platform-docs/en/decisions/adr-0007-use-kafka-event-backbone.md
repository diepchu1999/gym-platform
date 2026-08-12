# ADR-0007: Async Eventing — Transactional Outbox now, Kafka later

> English version. Vietnamese (canonical): [`../../vi/decisions/adr-0007-use-kafka-event-backbone.md`](../../vi/decisions/adr-0007-use-kafka-event-backbone.md).

## Status
Accepted — Outbox and in-process polling relay adopted; Kafka deferred.

## Context
Side-effects (notifications, audit, reporting, CRM follow-up) must not endanger core transactional flows (payment, booking, check-in, quota, stock), which need strong consistency in PostgreSQL. We want to capture domain events reliably from day one, but introducing a Kafka broker now adds operational cost before async consumers are actually needed.

## Decision
Adopt the **Transactional Outbox now**: business modules call the narrow
`messaging.api.OutboxRecorder` port, and the `messaging` module appends events to
`outbox_event` within the same DB transaction as the business change. **Kafka is
deferred ("later")**: when async delivery is needed, add an **Outbox Relay**
(polling first, **Debezium CDC** later) that publishes committed events to
**Kafka** for idempotent consumers. Core consistency-critical decisions remain
transactional in PostgreSQL and are never moved into Kafka.

From P9, a polling relay runs **inside the same Spring Boot deployable**, claims
events through PostgreSQL `FOR UPDATE SKIP LOCKED`, and invokes consumers through
a transport-neutral `EventDispatcher`. Consumers deduplicate through
`processed_event` in the same transaction as their side effect. Kafka remains a
later transport replacement; consumer contracts and idempotency do not need to
be rewritten when it arrives.

## Consequences
Positive: events remain durable, asynchronous side effects work before a broker
is operated, and the dispatcher seam makes Kafka adoption non-breaking for
consumers. Trade-offs: polling adds database load; consumers require
idempotency/deduplication; side effects are eventually consistent.

## Rules
- The `outbox_event` row is written in the **same transaction** as the aggregate change (no event without commit).
- Each event has a unique id; future consumers dedupe (idempotency table).
- Polling preserves order within an aggregate; a `FAILED` event blocks only its
  own aggregate.
- Events without a consumer are closed as `PUBLISHED`; consumers added later do
  not automatically replay history and require a separate backfill plan.
- Do NOT move payment/booking/quota/stock decisions into eventing — keep them transactional in PostgreSQL (`CLAUDE.md` Race Condition Protection).
- Topics (when Kafka lands) keyed by aggregate id for ordering; propagate trace context via headers (ADR-0008).
- Supersedes the earlier "Kafka as immediate backbone" framing.
