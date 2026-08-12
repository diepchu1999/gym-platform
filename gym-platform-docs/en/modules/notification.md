# Module: Notification

> English version. Vietnamese (canonical): [`../../vi/modules/notification.md`](../../vi/modules/notification.md).

## Purpose

Store a durable, branch-scoped notification queue for a future real delivery
worker. P8.E only records, reads, and preserves an honest delivery lifecycle; it
does not call SMS/email/push/Zalo providers and contains no sender worker.

## Outbox and P9 boundary

- Business modules continue recording domain events through
  `messaging.api.OutboxRecorder`.
- Business modules must not import or call `notification.api`.
- P9 owns the outbox relay. The relay reads committed events, maps them to a
  `NotificationRequest`, and calls `notification.api.NotificationRecorder`
  inside a transaction.
- P8.E does not consume `messaging.outbox_event`. Notification contains no
  temporary in-process dispatcher.

This boundary preserves one-way dependencies and prevents payment, booking,
CRM, or another business module from depending directly on delivery mechanics.

P9.2 now enqueues `PENDING` SMS messages for membership activation, booking
creation, booking cancellation, and booking no-show. The relay never calls a
provider and never marks a message `SENT`; a real delivery worker remains a
separate post-roadmap concern.

## Queue model

Each message has a business code such as `NTF-000001`, a `branch_id` snapshot,
an optional logical member reference, channel, template, JSON payload, and
scheduled delivery time. APIs accept and return business codes only; primary
keys are not exposed.

```text
PENDING -> SENT
PENDING -> FAILED
SENT, FAILED -> terminal within P8.E
```

- `NotificationRecorder.enqueue(...)` always creates `PENDING` and requires an
  existing transaction (`Propagation.MANDATORY`).
- Only a real worker/provider integration may call `markSent`, after the
  provider confirms delivery. P8.E never pretends to send and marks `SENT`.
- `markSent` and `markFailed` use guarded updates with
  `WHERE status='PENDING'`; only one concurrent finalizer can win.
- `FAILED` requires `failed_at` and `last_error`, and increments `retry_count`.
  Actual retry/requeue orchestration belongs to the future sender worker.
- Database constraints keep timestamps and error details consistent with the
  status, so direct SQL cannot create a falsely `SENT` message either.

## Scope and permission

`branch_id` is snapshotted at enqueue time so search and authorization require
no cross-schema query. Every read API checks `NOTIFICATION_VIEW` for the branch.

| Permission | Roles |
|---|---|
| `NOTIFICATION_VIEW` | Super Admin, Operation Manager, Branch Manager, Customer Care, Marketing Staff |

## Current API

Base path: `/api/v1/admin/notifications`.

- `GET /{notificationCode}` reads detail and authorizes against the message's
  branch snapshot.
- `GET ?branchCode=...` searches by member, channel, status, and scheduled-time
  range; paging uses `count(*) OVER()`.

There is no HTTP endpoint to enqueue, send, retry, or mark status. The P9
Postman flow produces a real domain event, runs the relay, then uses read APIs
to confirm that the resulting message remains `PENDING`.

## Critical tests

- Enqueue resolves branch/member through module APIs and always writes
  `PENDING`.
- A `SENT/FAILED` message cannot be finalized again; only one race participant
  can finalize a message.
- The database rejects `SENT` without `sent_at` and `FAILED` without failure
  details.
- Search is always branch-scoped and responses never expose primary keys.
