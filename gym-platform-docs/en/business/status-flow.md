# Status Flow Catalog

## Member Status

```text
LEAD -> REGISTERED -> KYC_PENDING -> ACTIVE
ACTIVE -> INACTIVE
ACTIVE -> SUSPENDED
ACTIVE -> BLACKLISTED
INACTIVE -> ACTIVE
SUSPENDED -> ACTIVE
```

Meanings:
- LEAD: potential customer, not yet registered as full member.
- REGISTERED: account/profile created.
- KYC_PENDING: waiting for CCCD/student verification.
- ACTIVE: valid member.
- INACTIVE: no active package or inactive for a long time.
- SUSPENDED: temporarily blocked by system/admin rule.
- BLACKLISTED: blocked due to serious issue.

Internal automated flows must not reactivate members in `INACTIVE`, `SUSPENDED`,
or `BLACKLISTED`. `INACTIVE`/`SUSPENDED -> ACTIVE` is available only through the
restoration action with `MEMBER_STATUS_RESTORE`, a required reason, and audit.
`BLACKLISTED` remains terminal in the system. Member restoration does not change
a membership or contract.

## KYC / Verification Status

```text
NOT_SUBMITTED -> PENDING -> APPROVED
PENDING -> REJECTED
PENDING -> REQUEST_RESUBMIT
APPROVED -> EXPIRED
```

## Trial Status

```text
CREATE_AFTER_KYC_APPROVED -> ACTIVE -> EXPIRED
ACTIVE -> CONVERTED
```

The current flow creates `trial_usage` only after KYC is `APPROVED`, so the record
is inserted directly as `ACTIVE`; it does not persist a transient `KYC_PENDING`
state and immediately transition it in the same request. `KYC_PENDING` and
`CANCELLED` remain in the database catalog for a future pre-KYC reservation flow,
if that flow is explicitly approved and implemented.

TODO: a lifecycle job must move `trial_usage` and its trial membership to `EXPIRED`
after `trial_ended_at`; scheduling is outside the current Member KYC + Trial epic.

## Membership Status

```text
PENDING_PAYMENT -> ACTIVE -> EXPIRED
ACTIVE -> SUSPENDED
ACTIVE -> CANCELLED
```

`PENDING_PAYMENT -> ACTIVE` is an internal provisioning transition after a valid
trial or payment. The admin API is not allowed to perform this transition.

## Contract Status

```text
DRAFT -> PENDING_SIGNATURE -> ACTIVE -> EXPIRED
DRAFT -> CANCELLED
PENDING_SIGNATURE -> CANCELLED
ACTIVE -> TERMINATED
ACTIVE -> SUSPENDED
SUSPENDED -> ACTIVE
```

## Payment Status

```text
UNPAID -> PENDING_PAYMENT -> PAID
PENDING_PAYMENT -> FAILED
PENDING_PAYMENT -> EXPIRED
PAID -> REFUNDED
PAID -> PARTIALLY_REFUNDED
```

## Installment Application Status

```text
DRAFT -> SUBMITTED -> PENDING_PROVIDER_APPROVAL -> APPROVED -> DISBURSED
PENDING_PROVIDER_APPROVAL -> REJECTED
DRAFT -> CANCELLED
SUBMITTED -> CANCELLED
```

`APPROVED` is not yet valid payment. Only the guarded
`APPROVED -> DISBURSED` action creates a `PAID` `INSTALLMENT` payment and
activates the contract/membership; it is the sole activation point for this
flow.

## Booking Status

```text
DRAFT -> PENDING_PAYMENT -> CONFIRMED -> CHECKED_IN -> IN_PROGRESS -> COMPLETED
CONFIRMED -> WAITING_CUSTOMER_CONFIRMATION -> CHECKED_IN
CHECKED_IN -> ABORTED
IN_PROGRESS -> ABORTED
WAITING_CUSTOMER_CONFIRMATION -> NO_SHOW
PENDING_PAYMENT -> EXPIRED
PENDING_PAYMENT -> CANCELLED
CONFIRMED -> CANCELLED
WAITING_CUSTOMER_CONFIRMATION -> CANCELLED
CONFIRMED -> NO_SHOW
NO_SHOW -> terminal
EXPIRED -> terminal
ABORTED -> terminal
CANCELLED -> REFUNDED
```

Notes:
- Free/quota bookings can skip PENDING_PAYMENT and go directly to CONFIRMED.
- Paid bookings should start as PENDING_PAYMENT and expire if not paid within hold time.
- `WAITING_CUSTOMER_CONFIRMATION` is optional; the scheduler may move
  `CONFIRMED` directly to `NO_SHOW` at `start_time + 30 minutes`.
- For group classes, completing the session batch-transitions
  `CHECKED_IN -> COMPLETED` bookings in the same transaction. Bookings that have
  not checked in remain unchanged so the no-show scheduler preserves the
  BR-021/022 30-minute deadline.
- Cancellation is not allowed after `CHECKED_IN`. `REFUNDED` is reserved for a
  future post-refund booking-status projection; P11 keeps an interrupted booking
  in `ABORTED` and tracks recovery through approval status and a separate refund.
- `ABORTED` represents a service that started and then stopped under BR-056…059.
  Entering this state releases all active resource slots in the same
  transaction. A successful resource reassignment does not change booking status.

## Recovery Approval and Manual Refund Status

```text
PENDING_APPROVAL -> APPROVED
PENDING_APPROVAL -> REJECTED

APPROVED + refundable money -> refund PENDING -> COMPLETED
```

- `REJECTED` is terminal and restores no money, session, or quota.
- On `APPROVED`, entitlements are restored from the saved eligibility snapshot;
  the policy is not recomputed from current state.
- A `PENDING` refund has been approved but the accountant has not yet recorded
  the external payout. The completing staff member must differ from the approver
  and must provide a note.
- `FAILED` remains in the refund schema for a future failure-handling flow; P11
  has no action that moves a refund into this status.

## Class Session Status

```text
SCHEDULED -> OPEN_FOR_BOOKING
OPEN_FOR_BOOKING -> FULL
FULL -> OPEN_FOR_BOOKING
OPEN_FOR_BOOKING -> ONGOING -> COMPLETED
FULL -> ONGOING -> COMPLETED
ONGOING -> ABORTED
SCHEDULED -> CANCELLED
OPEN_FOR_BOOKING -> CANCELLED
FULL -> CANCELLED
```

`FULL -> OPEN_FOR_BOOKING` occurs when a booking is cancelled and its slot is
restored before the class starts.
`ABORTED` is terminal and is used only when a BR-058 incident ends a class that
has started. Checked-in bookings become `ABORTED`; members who have not checked
in are gym-cancelled under BR-024. Incident approval or rejection applies
atomically to every child interruption.

Massage recovery credit follows:

```text
AVAILABLE -> CONSUMED
AVAILABLE -> EXPIRED (after 30 days or when the source VIP membership expires)
CONSUMED -> AVAILABLE (eligible cancellation while the credit remains valid)
```

Credits are claimed before weekly massage entitlement.
`free_quota_restored_at` prevents one booking from being restored by
cancellation and also producing another credit through interruption approval.

## Class Pass Status

```text
valid payment -> ACTIVE
ACTIVE -> USED_UP
USED_UP -> ACTIVE
USED_UP -> EXPIRED
```

A class pass is created as `ACTIVE` only after its `CLASS_PASS` order is
`PAID`. `USED_UP -> ACTIVE` occurs only when an eligible session is restored
within the pass validity period; restoration after expiry moves it to
`EXPIRED`.

## PT Session Pass Status

```text
valid payment -> ACTIVE
ACTIVE -> USED_UP
USED_UP -> ACTIVE
USED_UP -> EXPIRED
ACTIVE -> CANCELLED
```

P6.B2 consumes one session before creating the `CONFIRMED` PT booking.
`USED_UP -> ACTIVE` occurs only when an eligible cancellation restores a
session while the pass is valid; an expired pass moves to `EXPIRED`. `NO_SHOW`,
`ABORTED`, and ineligible cancellations do not restore a session.

## Private Room Status

`BOOKED` is retained in the schema but intentionally unused: scheduling and overlap protection belong to the booking engine. Only `MAINTENANCE` and `CLOSED` block future bookings.

```text
AVAILABLE -> IN_USE -> CLEANING -> AVAILABLE
AVAILABLE/CLEANING -> MAINTENANCE -> AVAILABLE
AVAILABLE/CLEANING/MAINTENANCE -> CLOSED -> AVAILABLE
```

Quota reservations for bookings requiring payment have a separate flow:

```text
HELD -> CONSUMED   (valid payment; reserved_minutes -> used_minutes)
HELD -> RELEASED   (payment hold expiry or cancellation while awaiting payment)
```

Both transitions are guarded; `CONSUMED` and `RELEASED` are terminal so payment callback and cleanup cannot both win.

## Equipment Status

```text
ACTIVE -> NEED_MAINTENANCE -> UNDER_MAINTENANCE -> ACTIVE
ACTIVE -> BROKEN -> UNDER_MAINTENANCE -> ACTIVE
ACTIVE -> RETIRED
BROKEN -> RETIRED
```

## Ticket Status

```text
NEW -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED
IN_PROGRESS -> WAITING_CUSTOMER
WAITING_CUSTOMER -> IN_PROGRESS
WAITING_CUSTOMER -> RESOLVED
```
