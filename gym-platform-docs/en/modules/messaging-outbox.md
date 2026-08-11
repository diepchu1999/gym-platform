# Module: Messaging / Outbox Relay

> English version. Vietnamese (canonical): [`../../vi/modules/messaging-outbox.md`](../../vi/modules/messaging-outbox.md).

## Purpose

The `messaging` module records domain events in the business transaction and
delivers committed events to asynchronous consumers. P9.1 builds polling and
operations APIs; P9.2 adds real notification and CRM consumers.

## Relay flow

```text
business transaction -> outbox_event PENDING
relay claim (SKIP LOCKED) -> EventDispatcher -> consumer
processed_event + side effect in one transaction -> PUBLISHED
failure -> rollback -> new transaction records backoff or FAILED
```

- Global order is best-effort by `(occurred_at,id)`; per-aggregate order is
  strict. A `FAILED` event blocks later events only for that aggregate.
- At most five attempts are made. Invalid payload/version is permanent.
  `FAILED` is dead-letter until a Super Admin requests retry.
- Events without a consumer become `PUBLISHED`. A consumer added later does not
  receive historical events; backfill is a separate operation.
- V056 closes old backlog as `PUBLISHED` without dispatch to prevent stale
  notifications during rollout to an environment with existing data.
- The scheduler remains disabled by default after P9.2. Set
  `OUTBOX_RELAY_ENABLED=true` only after the application version containing the
  consumers is deployed. This fail-closed rollout prevents a mismatched version
  from silently closing events without producing side effects.

## P9.2 consumers

| Consumer | Event | Side effect |
|---|---|---|
| `notification.membership-activated.v1` | `MembershipActivated` | enqueue `MEMBERSHIP_ACTIVATED` SMS |
| `notification.booking-lifecycle.v1` | `BookingCreated` | enqueue `BOOKING_CREATED` SMS |
| `notification.booking-lifecycle.v1` | `BookingCancellationRecorded` | enqueue `BOOKING_CANCELLED` SMS |
| `notification.booking-lifecycle.v1` | `BookingNoShowRecorded` | enqueue `BOOKING_NO_SHOW` SMS |
| `crm.booking-no-show.v1` | `BookingNoShowRecorded` | create an unassigned branch `NO_SHOW_CALL` task |

Each consumer deserializes its payload into a dedicated v1 record, validates
required fields, and resolves logical references through module APIs. An
invalid version/payload or a missing reference is a permanent failure; no
context-free notification or task is created. The `processed_event` marker and
side effect share one transaction, while CRM uniqueness by event/booking is a
second idempotency layer.

There is intentionally no `PaymentPaid` v1 consumer: its payload is inconsistent
across order types and lacks reliable member/branch context. TODO: publish a
complete v2 contract before adding notifications; do not cross-query schemas or
infer context from v1.

## API and permissions

Base path `/api/v1/admin/outbox-events`.

| API | Permission |
|---|---|
| `GET /summary`, `GET /`, `GET /{eventId}` | `OUTBOX_VIEW`: Super Admin, Operation Manager |
| `POST /{eventId}/retry` | `OUTBOX_RETRY`: Super Admin |

The API exposes no raw payload, database PK, or aggregate ID. Retry only permits
`FAILED -> PENDING`, resets the attempt cycle, and is audited without payload.

## Operations

- `OUTBOX_RELAY_ENABLED=false` remains the default. After deploying P9.2, set
  `OUTBOX_RELAY_ENABLED=true`, then monitor the relay summary and logs.
- A continuously rising `dueCount` means the relay is not progressing; a rising
  `failedCount` points to a contract or logical-reference failure.
- Inspect the sanitized `lastError`, fix the cause, then retry. Do not bulk retry
  without understanding the cause because strict aggregate ordering still holds
  later events.
