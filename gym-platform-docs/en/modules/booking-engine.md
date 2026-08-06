# Module: Booking Engine

## Purpose

Provide shared booking logic for PT, group class, private room, and massage.

## Booking Types

- PT
- GROUP_CLASS
- PRIVATE_ROOM
- MASSAGE

## Common Business Rules

- Resource cannot be double-booked.
- Member cannot book overlapping services.
- Paid booking starts as PENDING_PAYMENT.
- Free/quota booking can become CONFIRMED immediately.
- Customer can cancel at least 10 hours before start to receive refund/session/quota back.
- Cancellation within 10 hours is non-refundable unless gym-side issue.
- If customer does not arrive, CSKH calls and holds slot up to 30 minutes.
- After 30 minutes without arrival, booking becomes NO_SHOW.
- Customers must book at least 30 minutes before start time (BR-055).
- An interruption after check-in follows BR-056…059. The default is no
  restoration; the two full-refund exceptions require branch-manager approval.

## Common Status

- DRAFT
- PENDING_PAYMENT
- CONFIRMED
- WAITING_CUSTOMER_CONFIRMATION
- CHECKED_IN
- IN_PROGRESS
- COMPLETED
- ABORTED
- CANCELLED
- NO_SHOW
- EXPIRED
- REFUNDED

## Suggested Data Fields

Booking:
- id
- booking_code
- booking_type
- member_id
- branch_id
- resource_type
- resource_id
- start_time
- end_time
- status
- payment_status
- used_quota_type
- used_quota_amount
- cancellation_reason
- no_show_at
- created_at

Booking Hold:
- id
- booking_id
- expires_at
- status

Booking Event:
- id
- booking_id
- event_type
- actor_id
- note
- created_at

Resource Slot:
- `released_at IS NULL` means the resource is still reserved.
- `CANCELLED`, `NO_SHOW`, `EXPIRED`, and `ABORTED` set `released_at` instead of deleting
  the row, releasing the resource while preserving structured history.

Booking Interruption:
- This is a multi-row journal per booking; a session may be interrupted more than once.
- It records reason, resolution, approval status, restoration eligibility,
  previous/replacement resources, and the staff actor.
- `approval_status` declares `NOT_REQUIRED`, `PENDING_APPROVAL`, `APPROVED`, and
  `REJECTED`; P5 creates only the first two and does not execute approval/refund.

## Payment Hold
- Server-side duration: `BOOKING_PAYMENT_HOLD_DURATION=PT15M`; clients cannot
  provide or override it.
- `expires_at = min(now + holdDuration, start_time)`: a hold never outlives its
  booking start. A near-term booking therefore gets a short hold and may expire
  before payment; this is intentional and the hold must not be extended beyond
  `start_time`.
- `BOOKING_MIN_LEAD_TIME=PT30M` enforces BR-055: customers must book at least 30
  minutes ahead. It is server-controlled and clients cannot override it.
- The batch scheduler uses `FOR UPDATE SKIP LOCKED`; creation also lazily
  releases expired holds blocking the requested resources before slot insert.

## Lifecycle And Restoration
- `WAITING_CUSTOMER_CONFIRMATION` is optional. `CONFIRMED` may move directly to
  `NO_SHOW` at `start_time + 30 minutes`.
- `CANCELLED`, `NO_SHOW`, `EXPIRED`, and `ABORTED` release slots and append a
  `booking_event` in the same transaction.
- Cancellation only calculates and records `restorationEligible`,
  `refundEligible`, and `quotaRestorationEligible` in the outbox. P5 does not
  execute payment or quota restoration.
- `CHECKED_IN`/`IN_PROGRESS -> ABORTED` records only resolution and eligibility;
  P5 does not refund money/quota or issue compensation.
- Serious injury caused by staff negligence and facility incidents create
  `REFUND_PENDING/PENDING_APPROVAL`. No replacement for a trainer emergency
  creates `COMPENSATION_PENDING/NOT_REQUIRED`; customer-requested/other stops
  create `NONE`.
- A `TRAINER_EMERGENCY` resource reassignment releases the old slot and reserves
  the replacement for `[now, end_time)` in one transaction. Status is unchanged,
  the journal records `RESOURCE_REASSIGNED`, and `ex_resource_overlap` returns
  409 when the replacement is busy.

## Read Model
- Detail returns the booking, hold, resource slots, and event timeline without
  exposing internal member/branch IDs.
- Search uses offset pagination and `count(*) OVER()` with branch, member,
  booking type, status, time-window, and resource filters.
- Calendar requires `fromTime`/`toTime`, selects bookings overlapping
  `[fromTime, toTime)`, and supports the same business filters.
- All three read APIs require branch-scoped `BOOKING_VIEW`. Member references
  and resource slots are loaded in batches to avoid N+1 queries.

## API

- `POST /api/v1/admin/bookings`: staff creates a paid booking in
  `PENDING_PAYMENT`; the request cannot choose payment, quota, or status fields.
- `GROUP_CLASS` does not use the generic endpoint because the group-class module
  owns class capacity and resources.
- Quota/free creation and payment confirmation only use the narrow
  `booking.api.BookingProvisioning` port after the caller has secured entitlement.
- `GET /api/v1/admin/bookings/{bookingCode}`
- `GET /api/v1/admin/bookings?branchCode=...&page=1&size=20`
- `GET /api/v1/admin/bookings/calendar?branchCode=...&fromTime=...&toTime=...`
- `POST /api/v1/admin/bookings/{bookingCode}/cancel-member-request`
- `POST /api/v1/admin/bookings/{bookingCode}/cancel-by-gym`
- `POST /api/v1/admin/bookings/{bookingCode}/check-in`
- `POST /api/v1/admin/bookings/{bookingCode}/wait-customer-confirmation`
- `POST /api/v1/admin/bookings/{bookingCode}/start`
- `POST /api/v1/admin/bookings/{bookingCode}/complete`
- `POST /api/v1/admin/bookings/{bookingCode}/mark-no-show`
- `POST /api/v1/admin/bookings/{bookingCode}/interrupt`
- `POST /api/v1/admin/bookings/{bookingCode}/reassign-resource`

## Race Conditions

- Two members book last class slot.
- Two members book same PT slot.
- Two members book same private room slot.
- Quota deducted twice.
- Payment callback confirms booking twice.

## Tests

- Create booking successfully.
- Prevent overlapping resource booking.
- Cancel before 10 hours with refund.
- Cancel within 10 hours without refund.
- No-show after 30 minutes.
- Expire unpaid booking hold.

P5 is not connected to payment yet, so a booking created by the generic endpoint
will exhaust its hold and become `EXPIRED`. Smoke tests place a booking in
`CONFIRMED` through a SQL fixture; there is no staff-confirm action added for tests.

Booking creation writes `BookingCreated` to the transactional outbox. The
`CONFIRMED`, `CANCELLED`, `NO_SHOW`, `EXPIRED`, `ABORTED`, and resource
reassignment also write their corresponding events/outbox entries; P5 still has
no relay/Kafka publisher.
