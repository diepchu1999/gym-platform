# Module: Private Room

## Purpose

Manage private gym rooms and hourly booking.

## Actors

- VIP Member
- Member
- Receptionist
- CSKH
- Operation Manager
- Branch Manager
- Cleaner
- Super Admin

## Business Rules

- Private room must be booked before use.
- VIP has private room monthly hour quota.
- Each booking can be at most 2 hours.
- When VIP quota is insufficient, the system consumes the remaining quota and charges for the excess time.
- A non-VIP member may rent a room by paying the full hourly charge; no quota is allocated or consumed.
- Only `MAINTENANCE` and `CLOSED` block future bookings. Booking overlap is controlled by the booking engine.

### Monthly Quota Notes

- The quota month is derived from `booking.start_time` in `Asia/Ho_Chi_Minh`.
- Quota is a snapshot: an in-month upgrade raises `total_minutes` to the greater entitlement; a downgrade does not reclaim granted quota and applies next month.
- If multiple VIP memberships are active, use the highest entitlement rather than adding them together.
- `used_minutes` is committed quota; `reserved_minutes` is quota held for `PENDING_PAYMENT` bookings. The DB constraint `used_minutes + reserved_minutes <= total_minutes` is the authoritative over-allocation guard.
- A quota-only booking increments `used_minutes` directly. A mixed quota-and-paid booking increments `reserved_minutes` and creates a reservation whose expiry matches the payment hold.
- Valid payment moves the reservation `HELD -> CONSUMED` while moving minutes from `reserved_minutes` to `used_minutes`. Hold expiry or cancellation while awaiting payment moves `HELD -> RELEASED` while decrementing `reserved_minutes`.
- Lazy cleanup runs before each allocation; the scheduler is supplementary. Each operation updates the reservation ledger and quota counter in one transaction with guarded SQL, so callback and cleanup cannot both win.

### Pricing Notes

- Pricing uses actual minutes: `paidMinutes = durationMinutes - quotaMinutes`, `paidAmount = hourlyPrice * paidMinutes / 60`.
- Time is not rounded to a billing block. Money is rounded once at the final result to the currency minor unit (`VND`: scale 0, `HALF_UP`).
- `quotaMinutes`, `paidMinutes`, `paidAmount`, `hourlyPriceSnapshot`, and `currency` are snapshotted on the booking. Later room price changes do not reprice an existing booking.
- The room currency must match the order currency when payment is wired in P6.C3; amounts in different currencies are never combined or compared.

### Quota Reservation Reconciliation

Run reconciliation after a callback/cleanup incident, when the displayed quota
balance looks wrong, and always before any manual data repair. Use the read-only query at
`gym-platform-api/src/main/resources/sql/privateroom/reconcile_quota_reservations.sql`.
A healthy result has no rows. A non-zero `difference` means
`private_room_quota.reserved_minutes` differs from the sum of `HELD`
reservations and must be investigated before data repair. The query also
returns `unexpired_reservation_minutes` to distinguish reservations still
within their hold from expired reservations not yet claimed by cleanup; the
counter decreases only after guarded cleanup changes the ledger to `RELEASED`.

### P6.C3 Payment Integration

- Use `OrderType.PRIVATE_ROOM`, not `BOOKING_EXTRA`: this charge confirms the
  initial private-room booking; `BOOKING_EXTRA` is reserved for incidental fees
  after a booking has already been established.
- The flow has two steps. `POST /private-rooms/bookings` creates the booking and
  price snapshot; `POST /orders/private-room-purchase` creates a contract-free
  order from that snapshot. The client never supplies amount, currency, or paid
  minutes.
- The order has exactly one `SESSION` item logically referencing `booking.id`.
  `private_room_booking.payment_order_id` plus a unique index ensures that only
  one order can own a booking, including concurrent requests with different
  idempotency keys.
- Before accepting payment, payment rechecks member, branch, order ownership,
  amount, currency, and the active payment hold through `privateroom.api`.
- In one valid-payment transaction, the order becomes `PAID`, the reservation
  moves `HELD -> CONSUMED`, quota moves `reserved -> used`, and only then does
  the booking move `PENDING_PAYMENT -> CONFIRMED`. Callback replay returns the
  prior result without moving quota or confirming the booking again.
- A quota-only booking creates no order. When an unpaid hold expires, booking
  automation marks the booking `EXPIRED`; private-room cleanup releases the
  reservation by the same `expires_at`, without a reverse dependency from
  booking to private room.

### Room Status Notes

- `AVAILABLE`, `IN_USE`, and `CLEANING` describe the current operational state; they do not replace the booking calendar.
- `BOOKED` is retained for schema compatibility but intentionally unused. The schedule and overlap protection live in `booking.booking` and `booking.booking_resource_slot`; setting a room to `BOOKED` would incorrectly block future bookings.
- Check-in moves `AVAILABLE -> IN_USE`; completion or mid-session interruption moves `IN_USE -> CLEANING`; a Cleaner uses a dedicated action for `CLEANING -> AVAILABLE`.
- Managers control `MAINTENANCE` and `CLOSED`. This epic does not model time-bounded maintenance, so both statuses block fail-closed.

## Main Flow

1. Member selects branch, private room, date, and time.
2. System validates max 2-hour duration.
3. System checks room availability.
4. System checks VIP quota.
5. If quota covers the full duration, the booking becomes `CONFIRMED` and quota moves directly into `used_minutes`.
6. If payment is required, the booking becomes `PENDING_PAYMENT`; its quota portion remains in `reserved_minutes` until the payment-hold deadline.
7. Member arrives and checks in.
8. Room becomes IN_USE.
9. Booking completes and room moves to CLEANING/AVAILABLE.

## Suggested Data Fields

Private Room:
- id
- code
- branch_id
- room_id
- name
- capacity
- status
- hourly_price
- currency

Private Room Quota:
- id
- member_id
- year_month
- total_minutes
- used_minutes
- reserved_minutes

Private Room Quota Reservation:
- id
- booking_id
- quota_id
- reserved_minutes
- expires_at
- status
- consumed_at
- released_at

Private Room Booking Detail:
- booking_id
- private_room_id
- member_id
- private_room_quota_id
- duration_minutes
- quota_minutes
- paid_minutes
- paid_extra_amount
- hourly_price_snapshot
- currency
- payment_hold_expires_at
- payment_order_id
- quota_restored_at

## API Suggestions

- `POST /api/v1/admin/private-rooms`
- `PUT /api/v1/admin/private-rooms/{privateRoomCode}`
- `GET /api/v1/admin/private-rooms`
- `GET /api/v1/admin/private-rooms/{privateRoomCode}`
- `GET /api/v1/admin/private-rooms/{privateRoomCode}/calendar`
- `POST /api/v1/admin/private-rooms/{privateRoomCode}/maintenance`
- `POST /api/v1/admin/private-rooms/{privateRoomCode}/close`
- `POST /api/v1/admin/private-rooms/{privateRoomCode}/reopen`
- `POST /api/v1/admin/private-rooms/{privateRoomCode}/cleaning-complete`
- `POST /api/v1/admin/private-rooms/bookings`
- `POST /api/v1/admin/orders/private-room-purchase`
- `POST /api/v1/admin/orders/{orderCode}/payments/counter`
- `POST /api/v1/admin/orders/{orderCode}/payments/online`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/cancel-member-request`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/cancel-by-gym`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/check-in`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/no-show`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/start`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/complete`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/interrupt`

## Edge Cases

- Booking duration greater than 2 hours.
- VIP quota insufficient.
- Room enters maintenance after booking; existing bookings require separate operational handling.
- Customer late; CSKH holds 30 minutes.
- No-show.

## Tests

- VIP books with quota.
- Reject booking over 2 hours.
- Prevent room double-booking.
- Deduct quota atomically.
- Two bookings targeting the same remaining quota are serialized on the quota row; the later booking is priced from the quota actually left.
- Payment callback and reservation cleanup cannot both claim one reservation.
- Cancel before 10 hours restores quota.
