# P9 — Messaging: Transactional Outbox + Idempotent Relay

> English version. Vietnamese (canonical): [`../../../vi/architecture/data-model/p9-messaging-outbox.md`](../../../vi/architecture/data-model/p9-messaging-outbox.md).

Sources: ADR-0007 (Outbox now / Kafka later), `solution-architecture.md` §7.

## Scope
`outbox_event`, an in-process polling relay, and `processed_event` for consumer
deduplication. The transport-neutral `EventDispatcher` is the seam that allows
Kafka to replace polling later without rewriting business consumers.

## `outbox_event`
| Column | Type | Constraint | Note |
|---|---|---|---|
| id | BIGINT | PK identity | write order |
| event_id | UUID | NOT NULL DEFAULT gen_random_uuid(), UNIQUE | global id (pgcrypto, V001) |
| aggregate_type | VARCHAR(40) | NOT NULL | 'payment','booking','contract',... |
| aggregate_id | BIGINT | NOT NULL | aggregate id (Kafka ordering key later) |
| event_type | VARCHAR(60) | NOT NULL | 'PaymentPaid','BookingConfirmed',... |
| payload | JSONB | NOT NULL | event data |
| occurred_at | timestamptz | NOT NULL DEFAULT now() | |
| status | VARCHAR(15) | NOT NULL DEFAULT 'PENDING', CHECK IN ('PENDING','PUBLISHED','FAILED') | |
| published_at | timestamptz | NULL | |
| retry_count | INT | NOT NULL DEFAULT 0 | |
| next_attempt_at | timestamptz | NOT NULL DEFAULT now() | earliest next claim time |
| last_attempt_at | timestamptz | NULL | latest dispatch attempt |
| failed_at | timestamptz | NULL | dead-letter timestamp |
| last_error | TEXT | NULL | sanitized operational failure, never payload |
| created_at | timestamptz | NOT NULL DEFAULT now() | |

- **Core rule**: write `outbox_event` in the **same transaction** as the business change (no event without commit).
- A partial `(next_attempt_at, occurred_at, id) WHERE status='PENDING'` index
  supports polling; the aggregate index supports per-aggregate ordering.
- The relay globally prioritizes `(occurred_at, id)` and claims with
  `FOR UPDATE SKIP LOCKED`. A later event for the same
  `(aggregate_type, aggregate_id)` is eligible only when no older
  `PENDING/FAILED` event remains. A failed aggregate does not block another.
- Dispatch, the `processed_event` claim, and the side effect share one
  transaction. `UNIQUE(consumer_name,event_id)` prevents replay from producing
  a second side effect.
- Success moves to `PUBLISHED`. Transient failures retry at most five times with
  exponential backoff; invalid payload/version or five failures move to
  `FAILED`. Failure metadata is written in a new transaction after the side
  effect transaction rolls back.
- An event with no consumer is marked `PUBLISHED` instead of remaining pending
  forever. **Consequence:** adding a consumer later does not replay old events
  already marked `PUBLISHED`; any backfill needs a separate scoped and
  idempotent plan.
- The scheduler remains disabled by default (`OUTBOX_RELAY_ENABLED=false`) even
  after P9.2 and is enabled through configuration only after the matching
  consumer version is deployed. This prevents a mismatched rollout from
  closing events as no-consumer events.
- **Later**: the relay transport may move to Debezium CDC + Kafka; consumers
  remain idempotent.

## V056 cutover

When relay support is deployed to an existing environment, V056 marks every
pre-migration `PENDING` row as `PUBLISHED` without dispatching it. This prevents
stale SMS/email and CRM tasks for bookings, payments, and test data from days
earlier. The relay processes only events created after the cutover.

## `processed_event` (consumer idempotency)
id · consumer_name VARCHAR(60) NOT NULL · event_id UUID NOT NULL · processed_at timestamptz NOT NULL DEFAULT now().
- `UNIQUE(consumer_name, event_id)` means one side effect per consumer and event.
  The marker must be inserted in the same transaction as the side effect; both
  roll back together on failure.

Consumer names include a version, for example
`notification.membership-activated.v1`, so contract changes are explicit.

## Why split "now/later"
- `outbox_event` guarantees **no lost events** even before Kafka exists.
- When an async backbone is needed, just add the relay + consumers — **no change** to core business logic.
- Core decisions (payment/booking/quota/stock) stay transactional in PostgreSQL — Kafka only carries resulting facts.

## Operations API

Base path `/api/v1/admin/outbox-events`:

- `GET /summary`, `GET /`, and `GET /{eventId}` require `OUTBOX_VIEW`.
- `POST /{eventId}/retry` accepts only `FAILED` events, resets the retry cycle
  through a guarded update, and requires `OUTBOX_RETRY`.
- Responses expose neither raw payload, database PK, nor internal aggregate ID.
  Retry is audited without payload or failure content in the audit snapshot.

## Migrations

- `V025__outbox.sql`: `outbox_event` and `processed_event`.
- `V056__outbox_relay_foundation.sql`: cutover, retry metadata, relay indexes,
  and operations permissions.
- `V057__outbox_consumers_foundation.sql`: unassigned CRM no-show tasks,
  booking-code snapshot, and event/booking idempotency constraints.
