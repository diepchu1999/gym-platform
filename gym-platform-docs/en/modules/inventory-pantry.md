# Module: Product Inventory + Pantry

> English mirror. Canonical Vietnamese: [`../../vi/modules/inventory-pantry.md`](../../vi/modules/inventory-pantry.md).

## Purpose

Manage the partner/product catalog, branch-scoped stock, the stock-movement
ledger, purchasing, POS sales, and pantry sales. This module owns the
`inventory` schema. The `equipment` module is an independent bounded context
with no dependency on inventory.

## Actors and permissions

- `INVENTORY_VIEW`: Super Admin, Operation Manager, Branch Manager,
  Receptionist, Accountant, and Partner Manager.
- `INVENTORY_MANAGE`: Super Admin, Operation Manager, Branch Manager, and
  Partner Manager.
- `POS_SELL`: Super Admin, Branch Manager, and Receptionist.
- `PANTRY_SELL`: Super Admin, Branch Manager, and Receptionist.

Older documentation calls the stock-management actor "Inventory Staff", but no
such role exists in the current catalog. `PARTNER_MANAGER` is the closest role;
no new role is introduced without a business decision.

## P7.A — Inventory Foundation

P7.A implements:

- The `product_partner` and `product` catalog.
- Current stock per `(product, branch)` in `inventory_stock`.
- The immutable `stock_movement` ledger.
- Purchase orders following `DRAFT -> ORDERED -> RECEIVED`.
- Paged search for the catalog, purchase orders, stock, and movements.

PostgreSQL sequences and column `DEFAULT`s generate business codes:

- Product partner: `PAR-000001`.
- Product SKU: `SKU-000001`.
- Purchase order: `PO-000001`.
- Stock transfer: `TRF-000001`.
- Stock adjustment: `ADJ-000001`.

Clients do not supply these codes, and APIs never expose primary keys.
`product_type` is the single source of truth for `GYM_SUPPORT`, `SUPPLEMENT`, and
`PANTRY`; `is_pantry` was removed to avoid duplicate state.

## Counter and ledger

`inventory_stock.quantity` is the operational source of truth for current
availability and race protection. `stock_movement` is the immutable ledger for
audit and reconciliation. Every stock-changing action must update the counter
and append a movement in the **same transaction** through a narrow,
intent-specific write port. No generic quantity setter is exposed.

For `track_batch=true`, `product_batch` is the authoritative detail and
`inventory_stock` is an aggregate that must equal the sum of batch quantities
at the branch. A deferred constraint trigger verifies this invariant at commit,
so one transaction can update batch, stock, and ledger in a clear order but
cannot commit a partial state. A `track_batch=false` product cannot have batch
rows.

The inventory schema uses the `DEFERRABLE INITIALLY DEFERRED` constraint triggers
`ck_batch_stock_consistency`, `ck_stock_transfer_batch_total`, and
`ck_untracked_transfer_has_no_batches`. They are evaluated at **COMMIT**, not at
the individual `INSERT`/`UPDATE`, so a Java service may finish its statements but
the transaction can still fail while leaving `@Transactional`. When diagnosing a
commit failure, inspect the inventory migration triggers even though no matching
check is visible in Java. `RestExceptionHandler` receives the exception outside
the transaction proxy and, after rollback, uses the inventory resolver to map
internal IDs to SKU/branch/transfer business codes instead of returning a generic
integrity message.

Signed quantity convention:

- `IMPORT`, `TRANSFER_IN`, and `RETURN`: positive.
- `SALE` and `TRANSFER_OUT`: negative.
- `ADJUSTMENT`: positive or negative, but never zero.

A DB constraint enforces this convention. A movement originating from a
business action carries `reference_type` + `reference_id`; a unique index
prevents replay from writing the same ledger action twice. A `SALE` movement
also snapshots the order business code in `reference_code`, so inventory can
display its source without joining the payment schema. P8 will mirror sensitive
actions into `audit_log`; P7 records outbox events through `messaging.api`.

### Reconciliation

When counter/ledger drift is suspected, run:

```bash
docker exec -i gym-platform-postgres \
  psql -U gym -d gym_platform \
  < gym-platform-api/src/main/resources/sql/inventory/reconcile_stock_ledger.sql
```

The query uses a `FULL JOIN`, so it detects stock without a ledger, ledger
without stock, and batches without stock. An empty result means the counter
matches the movement total and, for batch-tracked products, also matches the
batch total. Do not repair data directly from this output; investigate the
responsible action and use the appropriate adjustment/audit workflow.

## Purchasing

1. Create a `DRAFT` PO for an active partner and active branch.
2. The client supplies product SKU, quantity, and unit cost for each line, but
   never `line_amount` or `total_amount`.
3. The server calculates line amounts and the PO total and verifies every
   product belongs to the selected partner.
4. The `order` action guards `DRAFT -> ORDERED` and does not change stock.
5. The `receive` action first claims `ORDERED -> RECEIVED` with a guarded update.
6. A non-batch item is received as in P7.A. A batch-tracked item must supply
   allocations containing `productSku`, `batchNo`, `expiryDate`, and `quantity`;
   their total must exactly equal the item quantity. The server upserts each
   batch, then one SQL CTE updates `inventory_stock` and appends exactly one
   `IMPORT` movement referencing the PO item.
7. Everything runs in one transaction. A failed claim or item rolls back the
   status, counter, and ledger. Of two concurrent receive requests, exactly one
   wins.

`batchNo` is unique per `(product, branch)`. Receiving more stock into the same
batch is valid only when `expiryDate` matches exactly, including both values
being `NULL`.

## P7.B — Inventory Operations

### Expiry and FEFO

BR-064 blocks sales, transfers, and issues from a batch whose `expiry_date` is
before the transaction date in `Asia/Ho_Chi_Minh`. A batch expiring today is
still usable; `expiry_date=NULL` means no expiry. Issue paths lock batches with
`FOR UPDATE` and select `expiry_date ASC NULLS LAST, id ASC`; `id` is the stable
tie-break. P7.C uses the same order for POS/pantry sales.

An adjustment that writes off expired goods does **not** apply the expiry gate.
Staff must still identify the batch and record a reason when removing expired
stock.

To proactively find expired batches that still contain stock before a customer
attempts to buy them, run:

```bash
docker exec -i gym-platform-postgres \
  psql -U gym -d gym_platform \
  < gym-platform-api/src/main/resources/sql/inventory/list_expired_batches_with_stock.sql
```

This is a read-only operations query. Disposal must still go through a reasoned
stock adjustment; operators must not edit batch or stock quantities directly.

### Stock transfers

1. Creating `DRAFT` does not change stock; the creator needs
   `INVENTORY_MANAGE` at the source branch.
2. `DRAFT -> IN_TRANSIT`: the source branch atomically deducts stock and writes
   `TRANSFER_OUT`. Batch-tracked products are allocated by FEFO and each source
   batch is snapshotted in `stock_transfer_batch`. In-transit goods are not
   available at either branch.
3. `IN_TRANSIT -> COMPLETED`: the receiver needs `INVENTORY_MANAGE` at the
   destination branch. The system adds the snapshotted batches, aggregate stock,
   and `TRANSFER_IN` movement.
4. Cancelling `DRAFT` has no stock effect. Cancelling `IN_TRANSIT` restores the
   exact source batches and aggregate and writes `RETURN`. `COMPLETED` is
   terminal; mistakes require a reverse transfer or reasoned adjustment.

Status claims and guarded stock updates ensure that of two transfers competing
for the last stock, only one wins. A deferred constraint also requires the
batch-detail total of a tracked transfer to equal the transfer quantity.

### Stock adjustments

An adjustment requires `productSku`, `branchCode`, a non-zero `quantityDelta`,
and a reason. Batch-tracked products also require `batchNo`; `expiryDate` creates
a new batch or checks an existing one. The batch (when applicable), aggregate
stock, `stock_adjustment` record, and `ADJUSTMENT` movement change in one
transaction guarded against negative batch or stock. P8 will mirror this action
into `audit_log`; P7.B already records an outbox event.

## P7.A–P7.C API

- `POST/GET /api/v1/admin/inventory/partners`
- `GET /api/v1/admin/inventory/partners/{partnerCode}`
- `POST/GET /api/v1/admin/inventory/products`
- `GET /api/v1/admin/inventory/products/{productSku}`
- `POST/GET /api/v1/admin/inventory/purchase-orders`
- `GET /api/v1/admin/inventory/purchase-orders/{purchaseOrderCode}`
- `POST /api/v1/admin/inventory/purchase-orders/{code}/order`
- `POST /api/v1/admin/inventory/purchase-orders/{code}/receive`
- `GET /api/v1/admin/inventory/stock`
- `GET /api/v1/admin/inventory/stock-movements`
- `GET /api/v1/admin/inventory/batches`
- `POST/GET /api/v1/admin/inventory/stock-transfers`
- `GET /api/v1/admin/inventory/stock-transfers/{code}`
- `POST /api/v1/admin/inventory/stock-transfers/{code}/dispatch`
- `POST /api/v1/admin/inventory/stock-transfers/{code}/complete`
- `POST /api/v1/admin/inventory/stock-transfers/{code}/cancel`
- `POST/GET /api/v1/admin/inventory/stock-adjustments`
- `GET /api/v1/admin/inventory/stock-adjustments/{code}`
- `POST /api/v1/admin/orders/pos-purchase`
- `POST /api/v1/admin/orders/pantry-purchase`
- `POST /api/v1/admin/orders/{orderCode}/payments/counter`

Every request either carries `branchCode` or resolves the owning branch from the
PO and then applies branch-scoped authorization. Searches use
`count(*) OVER()`.

## P7.C — POS/Pantry Sale

1. A client creates a `POS_PRODUCT` or `PANTRY` order with member code, branch
   code, and product SKU + quantity items. The client **never supplies prices**.
   Inventory reads the current price, currency, and product type; payment
   snapshots `unit_price`, `line_amount`, and `total_amount` into the order.
2. The order reaches `PENDING_PAYMENT` without deducting or reserving stock. The
   price/currency snapshot is not recalculated at payment; the product must still
   be active and of the correct type, and its current currency must match the
   order.
3. Only `COUNTER_CASH` or `COUNTER_CARD` is accepted. In one transaction, payment
   and order are guarded to `PAID`, inventory deducts stock, and a negative `SALE`
   movement is written. If stock has just run out, payment, order, stock, and
   ledger all roll back.
4. Non-batch products use an aggregate `quantity >= requested` deduction.
   Batch-tracked products lock and deduct non-expired batches by FEFO, then deduct
   aggregate stock and write the ledger. The deferred trigger enforces batch sum
   equals aggregate at commit.
5. Pantry applies `[06:00, 22:00)` in `Asia/Ho_Chi_Minh` only when the order is
   **created**. `POS_PRODUCT` is unrestricted, and a later valid counter payment
   does not fail merely because the clock passed 22:00.

P7.C deliberately does not support online payment and has no stock reservation.
Adding only an atomic callback-time deduction is insufficient because the
provider may already have captured money when stock runs out. Online sale must
first add a stock-reservation lifecycle; the counter implementation must not be
reused directly from a provider callback.

## Critical tests

- A PO can only be received from `ORDERED` and cannot be received twice.
- The counter and IMPORT movement are written by the same action/transaction.
- Batch totals always equal aggregate stock for `track_batch=true` products.
- Expired batches are blocked on issue/transfer but can still be written off by
  a reasoned adjustment.
- Of two transfers competing for the last stock, only one reaches `IN_TRANSIT`.
- Of two counter payments competing for the final item, only one commits; final
  stock is zero and never negative.
- A batch-tracked sale consumes the nearest expiry first and no-expiry batches
  last.
- Pantry enforces the half-open `[06:00, 22:00)` order-creation window; POS does
  not use that window.
- Stock remains non-negative and low-stock boundaries are evaluated consistently.
- Every read and write is constrained by branch permission.
