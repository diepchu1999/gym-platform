# P8 — CRM, Rating, Promotion, Notification, Report, Audit

> English version. Vietnamese (canonical): [`../../../vi/architecture/data-model/p8-crm-rating-promotion-notification-audit.md`](../../../vi/architecture/data-model/p8-crm-rating-promotion-notification-audit.md).

Sources: `modules/crm-customer-care.md`, `business/domain-map.md`, `business-rules.md`, `status-flow.md`.

## Scope
CRM: `crm_lead`, `crm_care_task`, `crm_care_note`, `crm_ticket`. Rating: `rating`. Promotion: `coupon`, `coupon_redemption`, `campaign`, `referral`. Notification: `notification_message`. Report: views (no base tables). Audit: `audit_log`.

## CRM / Customer Care

### `crm_lead`
id · code UNIQUE DEFAULT `CRL-` sequence · branch_id (logical→branch) · full_name · phone · email NULL · source · interested_branch_id (logical→branch) · interested_service · status CHECK IN ('NEW','CONTACTED','INTERESTED','VISITED','TRIAL_REGISTERED','CONVERTED','LOST') · assigned_to (logical→staff) · next_follow_up_at · converted_member_id (logical→member) · created_at/updated_at.
- `CONVERTED` requires `converted_member_id`; every other status requires NULL. Conversion is guarded from `TRIAL_REGISTERED` and audited.

### `crm_care_task`
id · task_code UNIQUE DEFAULT `CCT-` sequence · branch_id (logical→branch) · member_id (logical→member) · lead_id FK crm_lead (intra) · task_type CHECK IN ('TRIAL_FOLLOWUP','NO_SHOW_CALL','RENEWAL','COMPLAINT_FOLLOWUP','WELCOME') · related_booking_id (logical→booking) · assigned_to (logical→staff) NOT NULL · due_at NOT NULL · status CHECK IN ('OPEN','IN_PROGRESS','DONE','CANCELLED') · result · note · created_at/updated_at.
- P8.D creates `NO_SHOW_CALL` manually. Automatic creation from booking `NO_SHOW` waits for the P9 outbox relay; booking does not call CRM directly.

### `crm_care_note` (member timeline)
id · note_code UNIQUE DEFAULT `CCN-` sequence · branch_id (logical→branch) · member_id (logical→member) · author_staff_id (logical→staff) NOT NULL · note_type · note TEXT · created_at.

### `crm_ticket` (complaint/support/refund request)
id · ticket_code UNIQUE DEFAULT `CRT-` sequence · member_id (logical→member) · branch_id (logical→branch) NOT NULL · category · priority CHECK IN ('LOW','MEDIUM','HIGH','URGENT') · status CHECK IN ('NEW','ASSIGNED','IN_PROGRESS','WAITING_CUSTOMER','RESOLVED','CLOSED') · assigned_to (logical→staff) · description · resolution · created_at/updated_at.
- Assignment, progress, wait/resume, resolve, and close are separate guarded actions. Close is audited.

## Rating / Feedback

### `rating`
id · subject_type CHECK IN ('PT','CLASS','BRANCH','SERVICE','EQUIPMENT','SUPPORT') · subject_id BIGINT · author_member_id (logical→member) · booking_id (logical→booking) · branch_id (logical→branch) · rating SMALLINT CHECK (1..5) · comment · author_visible_to_subject BOOLEAN DEFAULT false · created_at.
- `rating.rating` is the single source of truth; P8.B drops `pt.pt_rating` so PT feedback cannot diverge across two tables.
- PT ratings require `booking_id`, allow at most one rating per PT booking, and force `author_visible_to_subject=false` at the database boundary.
- `RATING_VIEW` reads scores/content only. Only the separate endpoint guarded by `RATING_VIEW_AUTHOR` batch-resolves member identity, and every such read is audited.
- Internal PT submission accepts only a `COMPLETED` booking whose member and trainer are confirmed by `pt.api`. HTTP submission waits for the member-authentication epic.

## Promotion / Coupon

### `coupon`
| Column | Type | Constraint |
|---|---|---|
| id | BIGINT | PK identity |
| code | VARCHAR(40) | UNIQUE NOT NULL |
| name | VARCHAR(150) | |
| discount_type | VARCHAR(10) | CHECK IN ('PERCENT','FIXED') |
| discount_value | NUMERIC(14,2) | CHECK (>=0) |
| applies_to | VARCHAR(20) | CHECK IN ('PACKAGE','POS','ALL') |
| is_student_discount | BOOLEAN | DEFAULT false |
| valid_from / valid_to | timestamptz | |
| usage_limit | INT | NULL |
| used_count | INT | NOT NULL DEFAULT 0, CHECK (used_count>=0) |
| per_member_limit | INT | DEFAULT 1 |
| status | VARCHAR(20) | CHECK IN ('ACTIVE','PAUSED','EXPIRED') |
| created_at/updated_at | timestamptz | trigger |
- `used_count` counts only `CONSUMED` usages. Active reservations are counted
  from `coupon_redemption`, preventing reservations from overselling the limit.
- Applying a coupon locks its catalog row, releases expired reservations, then
  inserts under `usage_limit` and `per_member_limit` guards in the current
  transaction. Exactly one request can win the last usage.

### `coupon_redemption`
id · coupon_id FK coupon (intra) · member_id (logical→member) · order_id
(logical→payment.customer_order) · status CHECK IN
('RESERVED','CONSUMED','RELEASED') · reserved_at · expires_at · consumed_at NULL ·
released_at NULL · subtotal_amount · discount_amount · total_amount · currency ·
order_type · student_eligibility_verified · created_at ·
UNIQUE(coupon_id, order_id).
- `RESERVED` holds one usage for at most 30 minutes. Lazy cleanup before the
  next application and a `FOR UPDATE SKIP LOCKED` scheduler move expired rows to
  `RELEASED`; neither operation expires nor changes the order lifecycle.
- Payment atomically claims `RESERVED -> CONSUMED` and increments
  `coupon.used_count` in one CTE statement. An expired or released reservation
  rejects payment with instructions to create a new order or reapply the code;
  the system never silently reprices the order at full price.
- Release affects `RESERVED` rows only. A `CONSUMED` usage is never restored by
  either a full or partial refund.
- Student coupons snapshot eligibility at order creation, but eligibility is
  read from a currently valid student verification through `kyc.api`, never
  from `member.is_student`.

### Price snapshot on `payment.customer_order`
`subtotal_amount` is the item total before discounts; `discount_amount` is the
snapshotted reduction; a CHECK enforces
`total_amount = subtotal_amount - discount_amount`. The normalized coupon code
is part of the idempotency fingerprint, so changing the code cannot replay the
same key as the same order request.

Current catalog scopes are explicit: `PACKAGE` covers main packages, class
passes, and PT session passes; `POS` covers POS products and pantry; `ALL` is
the union of those two groups. Private-room and massage pricing remain owned by
their booking verticals and are outside coupon scope until an explicit product
decision extends that model.

### `campaign`
id · code UNIQUE · name · type · start_at · end_at · status CHECK IN ('DRAFT','RUNNING','ENDED').

### `referral`
id · referrer_member_id (logical→member) · referred_member_id (logical→member) UNIQUE · status CHECK IN ('PENDING','REWARDED','VOID') · reward NUMERIC(14,2) NULL · created_at.

## Notification

### `notification_message`
id · message_code UNIQUE (`NTF-`) · branch_id logical ref · member_id logical ref
NULL · channel CHECK IN ('EMAIL','SMS','PUSH','ZALO') · template_code NOT NULL ·
payload JSONB NOT NULL · status CHECK IN ('PENDING','SENT','FAILED') ·
scheduled_at · sent_at · failed_at · retry_count INT DEFAULT 0 · last_error ·
created_at · updated_at.
- P8.E is a durable queue; it has no sender/worker and does not consume outbox.
- P9 owns the outbox relay and calls `notification.api.NotificationRecorder`;
  business modules only record outbox events and do not import Notification.
- The lifecycle constraint requires `sent_at` for `SENT`,
  `failed_at/last_error` for `FAILED`, and no delivery result for `PENDING`.
- See [`../../modules/notification.md`](../../modules/notification.md).

## Report / Analytics
- No new base tables. Use **read-only query/SQL views** over business tables (revenue, booking, PT, inventory, conversion).
- Once Kafka lands (later): dedicated **projection** tables updated by consumers (eventual consistency). Designed at implementation time.

## Audit

### `audit_log` (append-only — NEVER deleted, per CLAUDE.md)
id · actor_type CHECK IN ('STAFF','MEMBER','SYSTEM') · actor_id BIGINT NULL ·
actor_code VARCHAR(60) · action VARCHAR(60) · entity_type VARCHAR(60) ·
entity_id BIGINT NULL · entity_code VARCHAR(80) · branch_id BIGINT NULL
(logical→branch) · before_data JSONB · after_data JSONB · ip_address · created_at.
- Written for sensitive actions: contract, payment, refund, package activation, permission change, KYC approval, inventory adjustment (domain-map Audit Log).
- Snapshots use business codes and never contain CCCD/hash, tokens, secrets,
  card data, or sensitive-document object keys.
- Indexes cover entity/actor IDs, created time, branch/time, entity code, and
  actor code.
- A database trigger rejects all `UPDATE/DELETE`; writes join the business
  transaction through `audit.api.AuditRecorder`.

## Planned migrations
`V021__crm.sql` · `V022__rating_promotion.sql` · `V023__notification.sql` ·
`V024__audit.sql` · `V051__audit_foundation.sql` · `V052__rating_foundation.sql` ·
`V053__promotion_coupon_foundation.sql` · `V054__crm_foundation.sql` ·
`V055__notification_queue_foundation.sql`.
