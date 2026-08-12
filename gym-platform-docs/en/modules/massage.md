# Module: Massage Booking

> English translation. Canonical Vietnamese:
> [`../../vi/modules/massage.md`](../../vi/modules/massage.md).

## Purpose

Manage the service catalog, rooms, staff availability, weekly free entitlement,
and paid massage bookings.

## Actors

- VIP Member
- Member
- Massage Staff
- Receptionist
- Customer Care
- Branch Manager
- Operation Manager
- Super Admin

## Entitlement and payment

- A VIP member with a remaining weekly free session consumes one session through
  an atomic update and receives a `CONFIRMED` booking.
- A VIP member whose weekly entitlement is exhausted receives a
  `PENDING_PAYMENT` booking without consuming another session. The amount comes
  from `massage_service.price`, and the currency comes from the service.
- A non-VIP member may pay the full service price under BR-063. No free massage
  entitlement is allocated or consumed.
- The client sends business codes only and cannot submit a price. Amount and
  currency are snapshotted into `massage_booking`; later service price changes
  do not reprice an existing booking.
- A paid booking is linked to one `MASSAGE` order. Only valid payment invokes
  `booking.api.BookingProvisioning.confirmAfterPayment` and moves the booking to
  `CONFIRMED`. A partial unique index on `payment_order_id` prevents a replay
  from creating a second link.
- A no-show loses the free session or payment. A valid cancellation under the
  10-hour rule records refund eligibility and restores exactly one consumed free
  session through a guarded update. The massage module does not execute refunds.

## Weekly entitlement cycle

- A week runs from Monday through Sunday in `Asia/Ho_Chi_Minh`.
- The week is derived from `booking.startTime`, not from request time.
- Weekly entitlement is a snapshot. An upgrade applies immediately through
  `total_free_count = GREATEST(current, new entitlement)`.
- A downgrade does not revoke entitlement already granted for the current week;
  the lower amount applies from the next week.
- When multiple VIP memberships are simultaneously effective, the highest
  entitlement is used; entitlements are not added together.

## BR-069 recovery credit

When a manager approves an interruption for a free booking, the system does not
modify a past weekly counter. It grants one single-use
`massage_recovery_credit`, expiring at the earlier of 30 days after approval or
the source VIP membership's end. The next booking claims an eligible credit by
guarded update before attempting weekly quota, so concurrent requests cannot
consume the same credit.

`free_quota_restored_at` is the shared claim marker for valid cancellation and
interruption recovery. If cancellation already restored the entitlement,
approval cannot grant another credit. Paid bookings receive no credit and keep
using P11's refund path.

## Resources and race conditions

Each booking creates two resource slots in the same transaction:

- `MASSAGE_ROOM` for the physical massage room.
- `MASSAGE_STAFF` for the assigned massage staff member.

P5's `booking.ex_resource_overlap` exclusion constraint is the authoritative
double-booking guard. The adapter translates conflicts separately for the room
and staff resource. Free entitlement is consumed by
`UPDATE ... WHERE free_used_count < total_free_count`. A request that loses the
last-session race receives `409` with the paid retry price and is never silently
converted to a paid booking.

## Main flows

### Free entitlement

1. Staff selects member, branch, service, room, massage staff, and start time.
2. The system validates the member, room, staff assignment, availability, and
   entitlement for the week containing `booking.startTime`.
3. The system consumes one session, creates a `CONFIRMED` booking with both
   resource slots, and records the massage ledger in one transaction.
4. Check-in, start, completion, and cancellation all use massage-owned actions.

5. A recovery credit is claimed before weekly entitlement. If that booking is
   validly cancelled, the credit is reopened only while it remains unexpired.

### Paid booking

1. The system creates a `PENDING_PAYMENT` booking with both resource slots and
   consumes no free entitlement.
2. `POST /api/v1/admin/orders/massage-purchase` creates one `MASSAGE` order with
   one `SESSION` item referencing the booking. `Idempotency-Key` is required.
3. Counter or online payment validates amount and currency against the
   server-side snapshot.
4. Successful payment moves the order to `PAID` and the booking to `CONFIRMED`
   in the same transaction. Callback replay returns the existing result without
   confirming again or touching free entitlement.

## Single write path

Massage creation, check-in, no-show, start, completion, cancellation, and other
operational actions must use the massage module's API/application services.
Generic booking write actions reject type `MASSAGE`; only shared detail, search,
calendar, and internal booking schedulers remain reusable. This keeps the quota
ledger, resource slots, and staff ownership consistent.

A `MASSAGE_STAFF` principal may manage attendance only for their own booking when
the permission is granted exclusively by that role. A branch manager with the
permission is not incorrectly restricted by this ownership check.

## Main APIs

- `POST /api/v1/admin/massage/services`
- `POST /api/v1/admin/massage/rooms`
- `PUT /api/v1/admin/massage/staff/{employeeCode}/availability`
- `POST /api/v1/admin/massage/bookings`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/check-in`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/no-show`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/start`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/complete`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/interrupt`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/cancel-member-request`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/cancel-by-gym`
- `POST /api/v1/admin/orders/massage-purchase`

All HTTP endpoints accept business codes and do not expose database primary
keys.

## Critical tests

- A VIP member with entitlement books for free; an exhausted VIP and a non-VIP
  use the paid path.
- Two requests race for the final free session: exactly one wins, and the loser
  receives `409` with the paid retry price.
- Room and staff overlaps are rejected with resource-specific messages.
- A valid cancellation restores one free session once; no-show restores none.
- Replayed payment callback does not confirm twice, create a second order link,
  or change free entitlement.
