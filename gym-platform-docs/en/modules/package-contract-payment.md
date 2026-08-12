# Module: Package + Contract + Payment

## Purpose

Manage package plans, member membership, contract creation/activation, payment, refund, and installment provider flow.

## Actors

- Member
- Receptionist
- Accountant
- Branch Manager
- Super Admin

## Package Types

- Trial 7 days.
- Monthly package.
- Quarterly package.
- Yearly package.
- VIP package.
- Student package.
- Group class pass.
- PT single session/package.
- Massage paid add-on.
- Private room paid extra booking.

## Business Rules

- Main gym packages are valid across all branches.
- Monthly/quarterly/yearly packages have unlimited check-in.
- Contract does not need manager approval.
- Contract becomes active after customer confirmation/signature and valid payment.
- Installment applies only to quarterly/yearly packages.
- Installment is handled by finance provider.
- Payment callbacks must be idempotent.

## Contract Status

- DRAFT
- PENDING_SIGNATURE
- ACTIVE
- EXPIRED
- TERMINATED
- CANCELLED
- SUSPENDED

In Stage A, signing only sets `signed_at` with a guarded update when
`status='PENDING_SIGNATURE' AND signed_at IS NULL`; the status remains
`PENDING_SIGNATURE`. `signed_at IS NOT NULL` means **signed and awaiting
payment**. Stage B moves the contract to `ACTIVE` only after a valid payment.
`effective_from` and `effective_to` remain `NULL` in Stage A and are populated
when Stage B activates the contract.

## Payment Status

- UNPAID
- PENDING_PAYMENT
- PAID
- FAILED
- EXPIRED
- REFUNDED
- PARTIALLY_REFUNDED

## Installment Status

- DRAFT
- SUBMITTED
- PENDING_PROVIDER_APPROVAL
- APPROVED
- REJECTED
- CANCELLED
- DISBURSED

`APPROVED` only confirms provider approval; funds have not reached the gym and
service must not activate. Only `DISBURSED` is valid payment. The
`APPROVED -> DISBURSED` action creates a `PAID` `INSTALLMENT` payment and then
uses the same activation chain as counter and online payment.

## Suggested Data Fields

Package Plan:
- id
- code
- name
- package_type
- duration_days
- price
- is_vip
- is_student_only
- is_active

Contract:
- id
- contract_code
- member_id
- package_plan_id
- sale_branch_id
- status
- signed_at
- effective_from
- effective_to
- total_amount

Order:
- id
- order_code
- member_id
- branch_id
- order_type
- status
- total_amount

Payment:
- id
- order_id
- payment_method
- payment_status
- provider
- provider_transaction_id
- amount
- paid_at

Installment Application:
- id
- order_id
- provider
- status
- provider_application_code
- submitted_at
- approved_at
- rejected_reason

## API Suggestions

- `GET /package-plans`
- `POST /api/v1/admin/orders/package-purchase`
- `GET /api/v1/admin/orders/{orderCode}`
- `GET /api/v1/admin/orders?branchCode=...`
- `POST /api/v1/admin/contracts/{contractCode}/sign`
- `GET /api/v1/admin/contracts/{contractCode}`
- `POST /api/v1/admin/orders/{orderCode}/payments/counter`
- `POST /api/v1/admin/orders/{orderCode}/payments/online`
- `POST /api/v1/payments/callback/{provider}`
- `POST /api/v1/admin/orders/{orderCode}/installments`
- `POST /api/v1/admin/installments/{applicationCode}/submit`
- `POST /api/v1/admin/installments/{applicationCode}/pending-provider-approval`
- `POST /api/v1/admin/installments/{applicationCode}/approve`
- `POST /api/v1/admin/installments/{applicationCode}/reject`
- `POST /api/v1/admin/installments/{applicationCode}/disburse`

## Stage A Implementation Contract: Contract + Order

- One package-purchase request creates `customer_order`, one
  `customer_order_item`, and `contract` in one transaction. The `payment` module
  calls the narrow `contract.api.ContractProvisioning` port and never writes the
  `contract` schema directly.
- The client only supplies `memberCode`, `branchCode`, `packagePlanCode`, and
  `quantity=1`. Price, line amount, total, and currency are server-owned
  snapshots from `membership.package_plan`.
- Items are batch inserted. The order recalculates
  `total_amount=SUM(line_amount)` and may transition from `DRAFT` to
  `PENDING_PAYMENT` only while that total is consistent and a contract is linked.
- `Idempotency-Key` is required. Its SHA-256 request fingerprint uses the four
  trimmed business fields, never raw JSON. Same key and fingerprint replays the
  created order; a different payload returns 409; a partial unique index resolves
  concurrent requests.
- PostgreSQL sequence/default expressions generate `CTR-*` and `ORD-*` codes.
- Package purchase supports only `MONTHLY`, `QUARTERLY`, `YEARLY`, `VIP`, and
  `STUDENT`. Trial and add-ons use dedicated flows. A `STUDENT` or
  `is_student_only=true` plan requires a currently approved, unexpired student
  verification read through `kyc.api`, not the stale `member.is_student` flag.
- Writes and signing require branch-scoped `PACKAGE_SELL`; detail/search require
  `ORDER_VIEW`, granted to Super Admin, Operation Manager, Branch Manager,
  Accountant, Receptionist, and Sales.
- Stage A does not create payment/membership records or activate contracts. The
  direct membership bypass is closed in Stage B.
- TODO(P8 audit): record the actor for order creation and signature confirmation.

## Stage B Implementation Contract: Payment + Activation

- Counter payment, a valid online callback, and a `DISBURSED` installment all
  call one transaction chain: payment `PAID` -> order `PAID` -> contract
  `ACTIVE` -> membership `ACTIVE` -> member `ACTIVE`.
- The contract must have `signed_at`; amount/currency are checked against the DB
  order snapshot, and neither client nor callback controls the amount.
- Online callbacks verify HMAC over raw bytes before JSON parsing. Valid replay
  returns the prior result; unique constraints and guarded SQL make activation
  exactly once.
- An installment may be created and disbursed only for a `QUARTERLY`/`YEARLY`
  plan with `installment_allowed=true`. Every transition is a dedicated guarded
  action; there is no generic status setter.
- `INSTALLMENT_CREATE` covers create/submit; `INSTALLMENT_MANAGE` covers pending
  provider approval, approve/reject, and disburse, always scoped to order branch.
- `POST /api/v1/admin/memberships` is removed. Admin cannot move a membership
  from `PENDING_PAYMENT` to `ACTIVE`; only narrow provisioning ports after a
  valid trial or payment may activate it.
- Payment, contract, and membership append outbox events through the `messaging`
  module in the same transaction. This stage only writes `PENDING` outbox rows;
  there is no relay/Kafka yet.
- Private-room payment uses a contract-free `PRIVATE_ROOM` order with exactly
  one `SESSION` item referencing the booking. Amount and currency come from the
  private-room-owned snapshot and are rechecked through `privateroom.api` before
  accepting money. Valid activation moves reserved quota to used quota and then
  confirms the booking in one transaction; callback replay repeats neither step.

## Manual Refund Vouchers (P11)

- Booking owns the interruption decision; payment creates a refund through a
  narrow API only after the interruption has been guarded to `APPROVED`.
- One interruption creates at most one refund through unique
  `source_interruption_code`. A refund is order-level and allocates its amount
  across one or more received payments. Both `PENDING` and `COMPLETED` refunds
  consume refundable capacity, preventing over-refunds.
- Installment money is refundable only after the finance application is
  `DISBURSED`. If the full requested amount is unavailable, approval rolls back
  and the interruption remains `PENDING_APPROVAL`; the system never silently
  reduces the amount.
- Approval and payout belong to different roles. The accountant pays cash or
  transfers money outside the system, then marks the refund `COMPLETED` with a
  required note. A database constraint prevents the approver from completing
  the same voucher.
- `FAILED` is reserved for a future failure workflow and has no P11 action.

Operational APIs:
- `GET /api/v1/admin/refunds?branchCode=...&status=PENDING&page=1&size=20`
- `GET /api/v1/admin/refunds/{refundCode}`
- `POST /api/v1/admin/refunds/{refundCode}/complete`

## Edge Cases

- Payment callback arrives twice.
- Contract signed but payment failed.
- Finance provider rejects installment.
- Member buys yearly package with installment.
- Member tries installment for monthly package.
- Refund after booking cancellation.

## Tests

- Buy package full payment.
- Activate contract after payment.
- Reject installment for monthly package.
- Handle duplicate payment callback safely.
- Create refund record.
