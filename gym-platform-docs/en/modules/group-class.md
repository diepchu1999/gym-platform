# Module: Group Class

## Purpose

Manage group class add-on packages, class sessions, booking, attendance, and capacity.

## Actors

- Member
- Instructor
- Receptionist
- CSKH
- Branch Manager
- Operation Manager
- Sales
- Super Admin

## Business Rules

- Group class is an add-on sold by number of sessions.
- A class pass is sold through a `CLASS_PASS` order with exactly one `SESSION`
  item and `quantity=1`; it does not require a contract.
- Only a valid payment that moves the order to `PAID` may create the class pass.
  This flow creates no membership and does not change member status.
- Trial includes 1 free group class session.
- Member needs active class pass or trial benefit to book.
- Class has type, instructor, room, schedule, and capacity.
- Do not allow booking when class is full.
- Do not allow room/instructor conflict.
- No-show loses session.
- Valid cancellation returns session.

## Main Flow

1. Sales/receptionist creates a `CLASS_PASS` order from a package plan with
   valid `total_sessions` and `duration_days`.
2. A valid payment moves the order to `PAID` and calls the narrow
   `groupclass.api.ClassPassProvisioning` port to create an `ACTIVE` pass.
3. Member selects a class session or uses the trial benefit.
4. System checks pass/benefit and capacity.
5. In one transaction, the system consumes a pass or claims the trial
   entitlement, increments `booked_count`, creates a `CONFIRMED` booking, and
   inserts `class_booking`.
6. Member attends and checks in.
7. Instructor/receptionist confirms attendance.
8. Booking completes.

### Incident after the class has started

`POST /api/v1/admin/group-classes/sessions/{sessionCode}/interrupt` records one
BR-058 incident for an `ONGOING` session. The session becomes terminal
`ABORTED`, releasing the room and instructor schedules. Only `CHECKED_IN` or
`IN_PROGRESS` bookings receive a `PENDING_APPROVAL` interruption; members who
have not checked in are gym-cancelled under BR-024 and stay outside BR-058.

A `class_session_incident` groups the per-member interruptions. A session can
have one incident, and an incident-booking pair can have one child. Managers
approve or reject the complete group atomically; direct child review is blocked
to prevent a partially reviewed group.

The unique index on `source_order_id` ensures one order creates at most one
class pass, including repeated provider payment callbacks.

Booking cancellation must use a group-class endpoint. A cancellation eligible
under BR-019/020, or a gym cancellation under BR-024, restores the entitlement
exactly once and decrements `booked_count` in the same transaction. A no-show
does not restore the entitlement.

## Attendance Source of Truth

`booking.status` is the only source of truth; `class_booking` does not store a
second attendance status. Roster reads batch-load bookings and map them as follows:

- `CONFIRMED`, `WAITING_CUSTOMER_CONFIRMATION` -> `BOOKED`.
- `CHECKED_IN`, `IN_PROGRESS`, `COMPLETED`, `ABORTED` -> `ATTENDED`.
- `NO_SHOW` -> `NO_SHOW`.
- `CANCELLED`, `EXPIRED`, `REFUNDED` -> `CANCELLED`.

`ABORTED` is displayed as `ATTENDED` because the member arrived and the session
started before it was interrupted; it does not mean the service was completed.

## Suggested Data Fields

Class Type:
- id
- code
- name
- description

Class Session:
- id
- class_type_id
- branch_id
- room_id
- instructor_id
- start_time
- end_time
- capacity
- booked_count
- status

Class Pass:
- id
- member_id
- class_type_scope
- total_sessions
- remaining_sessions
- valid_from
- valid_to
- status
- source_order_id

Class Booking Detail:
- booking_id
- class_session_id
- class_pass_id
- entitlement_restored_at

## Current APIs

- `POST /api/v1/admin/orders/class-pass-purchase`
- `GET|POST /api/v1/admin/group-classes/types`
- `GET /api/v1/admin/group-classes/types/{typeCode}`
- `GET|POST /api/v1/admin/group-classes/sessions`
- `GET /api/v1/admin/group-classes/sessions/{sessionCode}`
- `POST /api/v1/admin/group-classes/sessions/{sessionCode}/open|start|complete|cancel`
- `POST /api/v1/admin/group-classes/sessions/{sessionCode}/interrupt`
- `POST /api/v1/admin/group-classes/sessions/{sessionCode}/bookings`
- `GET /api/v1/admin/group-classes/sessions/{sessionCode}/bookings`
- `POST /api/v1/admin/group-classes/bookings/{bookingCode}/cancel-member-request`
- `POST /api/v1/admin/group-classes/bookings/{bookingCode}/cancel-by-gym`
- `POST /api/v1/admin/group-classes/bookings/{bookingCode}/attendance`

Generic booking write actions reject `GROUP_CLASS`; the group-class module calls
narrow `booking.api` ports so booking and entitlement records stay in one transaction.
The grouped manager queue is exposed at
`/api/v1/admin/class-session-interruptions`, with
`/{incidentCode}/approve|reject` actions.

## Technical Notes

When scheduling a class, its capacity must not exceed the room's declared
`capacity`. If `branch_room.capacity` is `NULL`, the system neither infers nor
applies a default capacity. This service-level check keeps class data consistent
with the declared room data without introducing a cross-schema constraint.

TODO (branch module): if a room capacity is later reduced below the capacity of
existing scheduled classes, those classes are not automatically invalidated.

The migration introducing `ABORTED` drops and rebuilds both GiST exclusion
constraints. This takes an `ACCESS EXCLUSIVE` lock; schedule deployment once the
table is large because class-session writes are blocked during index rebuild.

## Race Conditions

- Last slot booked by two members.
- Same class pass session deducted twice.
- Same member claims the trial entitlement in concurrent requests.
- Same member books the same class session twice.
- Instructor double-booked.
- Room double-booked.

## Tests

- Book class with class pass.
- Book class with trial benefit.
- Reject booking without pass.
- Reject full class.
- Cancel before 10 hours returns session.
- No-show consumes session.
