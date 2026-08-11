# Module: Promotion / Coupon

> English mirror. Vietnamese canonical: [`../../vi/modules/promotion.md`](../../vi/modules/promotion.md).

## Purpose

Manage the coupon catalog and snapshot discounted prices when an order is
created without accepting monetary values from clients. Promotion owns usage
limits, the 30-minute reservation, and coupon eligibility; payment continues to
own orders and settlement.

## Actors and permissions

- `PROMOTION_VIEW`: Super Admin, Operation Manager, Branch Manager, Marketing
  Staff, Sales, Receptionist.
- `PROMOTION_MANAGE`: Super Admin, Operation Manager, Marketing Staff.
- Applying a coupon has no separate permission. Sale endpoints retain the
  permission for their order type (`PACKAGE_SELL`, `POS_SELL`,
  `PANTRY_SELL`, ...).
- The catalog is global, while Marketing Staff is assigned by branch. Catalog
  APIs therefore accept `authorizationBranchCode` as the RBAC and audit context;
  that value does not make a coupon branch-specific.

## Application flow

1. An order endpoint accepts an optional `couponCode`, never client-supplied
   subtotal, discount, or total values.
2. Payment computes the subtotal from order items and calls
   `promotion.api.CouponApplication`.
3. Promotion locks the coupon, lazily releases expired reservations, checks its
   status/window/scope/student verification/usage/per-member limits, and reserves
   one usage for 30 minutes.
4. Promotion returns a `subtotal/discount/total` snapshot. Payment stores it on
   the order, and contract/payment continue with that discounted total.
5. Successful payment atomically consumes the reservation and increments
   `used_count` in the same order-activation transaction. A failed claim rolls
   the whole payment transaction back.

Under BR-065, an expired reservation or an order cancelled before payment
releases the usage, but the old order can no longer be paid at its discounted
price. Staff must create a new order or reapply the code if usages remain. The
system never silently reprices the old order at full price. The 30-minute limit
belongs only to the reservation and does not add an EXPIRED order state.

A `CONSUMED` usage is not restored after either a full or partial refund. The
release API claims `RESERVED` rows only, preventing callback replay or refund
handling from reducing `used_count` or reusing an already consumed coupon.

## Student coupons

Eligibility is read through
`kyc.api.KycDirectory.isStudentVerificationApproved` at order creation and
snapshotted on the redemption. It never trusts `member.is_student`, which does
not automatically clear when verification expires.

## Scope

- `PACKAGE`: main packages, class passes, and PT session passes.
- `POS`: POS products and pantry.
- `ALL`: the union of `PACKAGE` and `POS`.
- Private room and massage are currently outside coupon scope. Those verticals
  own service-price and entitlement snapshots; discounting them requires an
  explicit product decision and corresponding money-contract changes.

## Race safety and idempotency

- A coupon row lock serializes requests for the same code, while database
  reservation predicates ensure exactly one winner for the last usage.
- `per_member_limit` counts both consumed usages and active reservations.
- `UNIQUE(coupon_id, order_id)` prevents replay from creating a second
  redemption for one order.
- The normalized coupon code is included in the order fingerprint; reusing an
  idempotency key with another coupon returns `409`.
- The scheduler releases rows in batches with `FOR UPDATE SKIP LOCKED`; lazy
  cleanup means availability does not depend on scheduler uptime.

## Audit

Coupon create, update, pause/activate, and every successful application are
audited in the business transaction. Snapshots use business codes and price
data and contain no secrets or sensitive identity data.

## Admin API

- `POST /api/v1/admin/coupons`
- `PATCH /api/v1/admin/coupons/{code}`
- `PATCH /api/v1/admin/coupons/{code}/status`
- `GET /api/v1/admin/coupons/{code}`
- `GET /api/v1/admin/coupons`

Existing order-creation APIs accept an optional `couponCode` for supported
scopes; clients never call a separate endpoint to calculate their own price.
