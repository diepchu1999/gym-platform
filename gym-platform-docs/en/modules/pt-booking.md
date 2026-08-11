# Module: PT Booking

## Purpose

Manage 1-on-1 personal trainer booking.

## Actors

- Member
- PT
- Receptionist
- CSKH
- Branch Manager
- Operation Manager
- Super Admin

## Business Rules

- PT is 1-on-1.
- P6.B uses the conservative reading of BR-031: every session is fixed at 90
  minutes and clients cannot submit a duration. This remains an application
  policy rather than a database `= 90` constraint so a commercial policy change
  does not require a data migration.
- PT service operates from 06:00 to 22:00.
- Gym operates 24/24, but PT cannot be booked outside 06:00-22:00.
- Customer pays per PT session online or at counter.
- PT cannot have overlapping bookings.
- Member cannot have overlapping bookings.
- PT rating is anonymous to PT but visible to manager.
- PT packages are sold by tier. A pass can book only trainers in its snapshotted
  tier, except for the BR-060 entitlement tied to a promoted trainer.

## Trainer Profiles And Working Availability

- Trainer profiles are exposed through `PTR-xxxxxx` business codes; database
  primary keys are not exposed.
- PT tiers are runtime catalog data in `trainer_tier`, exposed as `PTT-xxxxxx`.
  `trainer_profile.trainer_tier_id` is mandatory and the free-text `level`
  column has been removed to avoid two sources of truth. `PT_TIER_MANAGE` is
  global and granted only to Super Admin and Operation Manager; Branch Managers
  assign an existing active tier through `PT_PROFILE_MANAGE`.
- `package_plan_tier` is a logical mapping owned by the PT module from one
  `PT_SESSION` package plan to one tier. PT-specific tier knowledge is not added
  to the `membership` schema.
- P6.B keeps one trainer profile per staff member. Creating or reactivating a
  profile requires an active staff member with a `PERSONAL_TRAINER` assignment
  at the profile's branch.
- Managers replace a trainer's complete availability schedule in one
  transaction. The trainer profile row is locked before delete/insert so
  concurrent replacements cannot produce a mixed schedule.
- Trainers read and replace only their own availability through
  `PT_MANAGE_OWN`. The service compares the JWT-resolved staff ID with
  `trainer_profile.staff_id`.
- `day_of_week` uses `0=Sunday`, `1=Monday`, ..., `6=Saturday`.

`trainer_availability.start_time/end_time` are PostgreSQL `TIME` values without
a time zone. They are always interpreted as local `Asia/Ho_Chi_Minh` time, never
as UTC. The V015 `ck_pt_hours` constraint only permits availability within
`06:00-22:00`. Booking also requires the complete PT session to fit inside one
availability window, so BR-032 has a durable database foundation while the
application check supplies defense in depth and a useful business error.

`trainer_profile.price_per_session` remains reference-only data and is not a
source of money. PT money comes only from `package_plan.price`.

TODO: when a more detailed PT pricing policy is approved, review or remove
`trainer_profile.price_per_session`; this reference field must not become a
second money source alongside `package_plan.price`.

## Selling Tier-scoped PT Packages

1. Staff creates an order through
   `POST /api/v1/admin/orders/pt-session-purchase` with
   `order_type=PT_SESSION`, exactly one `SESSION` item, `quantity=1`, and no
   contract.
2. The plan must be active, have `packageType=PT_SESSION`, have positive total
   sessions and valid duration, and be mapped to a tier in
   `pt.package_plan_tier`. A missing mapping is rejected before any order write.
3. Price and currency come only from `package_plan`; clients cannot submit a
   price.
4. A valid counter payment or online callback defensively rechecks the order,
   plan, and tier mapping before moving the order to `PAID`.
5. Payment calls the narrow `pt.api.PtSessionPassProvisioning` contract. The PT
   module resolves the mapping and creates a `pt_session_pass` with the tier
   snapshotted at activation time.
6. `ux_pt_session_pass_source_order_once` guarantees one pass per order. A valid
   callback/replay returns the existing pass and never creates a second pass.

## Tier-scoped Passes And Bookings

- `pt_session_pass.trainer_tier_scope_id` is never NULL and snapshots the tier
  at sale time. Remapping a plan or promoting a trainer never rewrites old passes.
- Pass consumption is one atomic `UPDATE`: the pass must belong to the member,
  be `ACTIVE`, have sessions remaining, be valid, and either match the trainer
  tier or have at least one `pt_booking.completed_by_trainer_at IS NOT NULL` for
  that exact pass/trainer pair.
- Each booking snapshots `pt_booking.trainer_tier_id`. Cancelled, `NO_SHOW`, and
  `ABORTED` bookings have no completion timestamp and cannot establish BR-060.
- Every session reserves `booking_resource_slot(resource_type='TRAINER')`.
  Booking engine constraint `ex_resource_overlap` is the race-safe trainer
  overlap guard; the PT module does not build a second overlap mechanism.
- An eligible 10-hour cancellation or gym cancellation claims
  `entitlement_restored_at` and restores exactly one session atomically. A
  `USED_UP` pass returns to `ACTIVE` only while valid; otherwise it becomes
  `EXPIRED`.
- All generic booking write actions reject `PT`. Creation, cancellation,
  attendance, lifecycle, interruption, and trainer reassignment go through PT
  endpoints so ownership, pass, snapshot, and restoration records stay aligned.

## Main Flow

1. Member selects PT, branch, date, and 90-minute slot.
2. System validates PT availability and service hours.
3. The system atomically consumes one session from a tier-compatible pass.
4. The system creates a `CONFIRMED` booking and its `TRAINER` resource slot in
   the same transaction. P6.B3 has already sold the pass through order/payment.
5. The member arrives and checks in.
6. The trainer starts and completes the session; only completion writes
   `completed_by_trainer_at`.
7. The member rates the trainer (P8, outside P6.B).

## Suggested Data Fields

Trainer:
- id
- staff_id
- branch_id
- trainer_tier_id
- specialties
- price_per_session
- status

Trainer Tier:
- id, code, name, description, status, sort_order

Package Plan Tier:
- package_plan_id, trainer_tier_id

PT Session Pass:
- id, code, member_id, trainer_tier_scope_id, total_sessions,
  remaining_sessions, valid_from, valid_to, status, source_order_id

Trainer Availability:
- id
- trainer_id
- day_of_week
- start_time
- end_time
- branch_id

PT Booking Detail:
- booking_id
- trainer_id
- pt_session_pass_id
- trainer_tier_id
- duration_minutes
- price
- completed_by_trainer_at
- entitlement_restored_at

PT Rating:
- Data lives only in `rating.rating`; `pt.pt_rating` no longer exists.
- `booking_id`, trainer `subject_id`, `author_member_id`, `branch_id`, rating,
  comment, `author_visible_to_subject=false`, and created_at.
- A rating is eligible only after the exact member/trainer PT booking is completed.
- Trainers may read their own scores/content but never the author under BR-035;
  managers use a separate `RATING_VIEW_AUTHOR` endpoint and that identity read is audited.
- There is no staff-facing HTTP submission endpoint. Submission waits for member
  authentication so the member expresses their own opinion instead of staff entering it.

## Current APIs (P6.B1-B3)

- `POST|PUT|GET /api/v1/admin/pt/tiers...`
- `PUT|GET /api/v1/admin/pt/package-plans/{packagePlanCode}/tier`

- `POST /api/v1/admin/pt/trainers`
- `PUT /api/v1/admin/pt/trainers/{trainerCode}`
- `GET /api/v1/admin/pt/trainers/{trainerCode}`
- `GET /api/v1/admin/pt/trainers?branchCode=...&page=1&size=20`
- `GET|PUT /api/v1/admin/pt/trainers/{trainerCode}/availability`
- `GET /api/v1/admin/pt/me`
- `GET|PUT /api/v1/admin/pt/me/availability`
- `POST /api/v1/admin/pt/bookings`
- `POST /api/v1/admin/pt/bookings/{bookingCode}/check-in|no-show|start|complete`
- `POST /api/v1/admin/pt/bookings/{bookingCode}/cancel-member-request|cancel-by-gym`
- `POST /api/v1/admin/pt/bookings/{bookingCode}/interrupt|reassign-trainer`
- `POST /api/v1/admin/pt/me/bookings/{bookingCode}/start|complete`
- `POST /api/v1/admin/orders/pt-session-purchase`
- `POST /api/v1/admin/orders/{orderCode}/payments/counter`
- `POST /api/v1/admin/orders/{orderCode}/payments/online`
- `POST /api/v1/payments/callback/{provider}`

Permissions:
- `PT_VIEW`: read branch-scoped profiles and availability.
- `PT_PROFILE_MANAGE`: create and update profiles.
- `PT_SCHEDULE_MANAGE`: update any trainer availability at a branch.
- `PT_MANAGE_OWN`: trainers read/update only their own data.
- `PT_TIER_MANAGE`: manage the global tier catalog and plan mappings.

Profile search uses `count(*) OVER()` and batch-resolves branches and staff
through module APIs, with no cross-schema query or N+1 loading.

## Edge Cases

- Book outside 06:00-22:00.
- PT unavailable or day off.
- Payment not completed before hold expiry.
- Customer late; CSKH holds 30 minutes.
- Customer no-show.
- PT cancels due to emergency.
- A session stopped partway and moved to `ABORTED` under BR-057..059 has no
  `completed_by_trainer_at`. It therefore does not count as a completed session
  and does not establish BR-060 grandfather rights for an old-tier pass. This is
  an intentional owner decision; if the policy changes, the grandfather
  condition in the atomic pass-consumption SQL is the single place to revise.

## Tests

- Book PT successfully.
- Reject slot outside operating hours.
- Prevent trainer double-booking.
- Prevent member overlapping booking.
- Rating hidden from trainer identity view.
- Two requests racing on the last pass session produce exactly one winner.
- An old-tier pass grandfathers only after the same pass/trainer pair completed a session.
- A repeated payment callback never creates a second PT pass for the same source order.
