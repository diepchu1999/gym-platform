# P7 — Inventory / POS / Pantry / Equipment & Maintenance

> English version. Vietnamese (canonical): [`../../../vi/architecture/data-model/p7-inventory-pantry-equipment.md`](../../../vi/architecture/data-model/p7-inventory-pantry-equipment.md).

Sources: `modules/inventory-pantry.md`, `equipment-maintenance.md`, `business-rules.md` (BR-047…054, BR-064).

## Scope
Inventory/POS: `product_partner`, `product`, `inventory_stock`, `stock_movement`, `product_batch`, `purchase_order(+item)`, `stock_transfer(+batch)`, `stock_adjustment`.
Pantry: reuses `product` (type PANTRY) + `product_batch`. POS sale reuses `order`/`order_item` (P3).
Equipment: `equipment_asset`, `maintenance_ticket`, `maintenance_history`.

## ERD
```mermaid
erDiagram
    product_partner ||--o{ product : supplies
    product ||--o{ inventory_stock : stocked
    product ||--o{ product_batch : batched
    product ||--o{ stock_movement : ledger
    stock_transfer ||--o{ stock_transfer_batch : allocates
    equipment_asset ||--o{ maintenance_ticket : reported
    maintenance_ticket ||--o{ maintenance_history : logs
```

## Inventory / POS

### `product_partner`
id · code UNIQUE DEFAULT sequence `PAR-000001` · name · type CHECK IN ('PARTNER','BRAND') · contact · active BOOLEAN · created_at/updated_at.

### `product`
id · sku UNIQUE DEFAULT sequence `SKU-000001` · name · category · product_type CHECK IN ('GYM_SUPPORT','SUPPLEMENT','PANTRY') · partner_id FK product_partner (intra) · price · currency · track_batch · active · created_at/updated_at. `product_type` is the sole source of truth for pantry classification; there is no parallel `is_pantry` flag.

### `inventory_stock` (stock per branch — BR-048)
| Column | Type | Constraint |
|---|---|---|
| id | BIGINT | PK identity |
| product_id | BIGINT | FK product (intra) |
| branch_id | BIGINT | logical ref → branch |
| quantity | INT | NOT NULL DEFAULT 0, **CHECK (quantity>=0)** |
| low_stock_threshold | INT | DEFAULT 0 |
| version | BIGINT | NOT NULL DEFAULT 0 |
| created_at/updated_at | timestamptz | trigger |
- `UNIQUE(product_id, branch_id)`.
- **Atomic deduction (BR-049)**: `UPDATE inventory_stock SET quantity=quantity-:q WHERE product_id=:p AND branch_id=:b AND quantity>=:q;` (0 rows ⇒ `OUT_OF_STOCK`).

### `stock_movement` (ledger)
id · product_id FK product (intra) · branch_id (logical→branch) · movement_type CHECK IN ('IMPORT','SALE','TRANSFER_IN','TRANSFER_OUT','ADJUSTMENT','RETURN') · quantity INT (signed) · reference_type · reference_id · nullable reference_code · created_by (logical→staff) · created_at. `IMPORT`/`TRANSFER_IN`/`RETURN` are positive; `SALE`/`TRANSFER_OUT` are negative; `ADJUSTMENT` may have either sign but cannot be zero. The counter and movement must be updated in the same transaction. A `SALE` snapshots the order business code in `reference_code` to avoid a cross-schema join to payment.

### `product_batch` (pantry expiry/lot — BR-051)
id · product_id FK product (intra) · branch_id (logical→branch) · batch_no · expiry_date DATE · quantity INT CHECK(>=0) · created_at/updated_at · UNIQUE(product_id, branch_id, batch_no). Deduct atomically by FEFO (`expiry_date ASC NULLS LAST, id ASC`). A deferred constraint requires the batch sum to equal `inventory_stock` for `track_batch=true`.

### `purchase_order` + `purchase_order_item`
purchase_order: id · po_code UNIQUE DEFAULT sequence `PO-000001` · partner_id FK product_partner (intra) · branch_id (logical→branch) · status CHECK IN ('DRAFT','ORDERED','RECEIVED','CANCELLED') · total_amount · created_at/updated_at.
purchase_order_item: id · purchase_order_id FK (intra) · product_id FK product (intra) · quantity CHECK(>0) · unit_cost · line_amount.

### `stock_transfer`
id · code UNIQUE DEFAULT sequence `TRF-000001` · product_id FK product (intra) · from_branch_id / to_branch_id (logical→branch, CHECK from<>to) · quantity CHECK(>0) · status CHECK IN ('DRAFT','IN_TRANSIT','COMPLETED','CANCELLED') · created_by · dispatched_at/completed_at/cancelled_at · created_at/updated_at.

### `stock_transfer_batch`
id · stock_transfer_id FK · source_batch_id FK · batch_no snapshot · expiry_date snapshot · quantity CHECK(>0) · created_at · UNIQUE(stock_transfer_id, source_batch_id). For a dispatched batch-tracked transfer, the detail total must equal the transfer quantity.

### `stock_adjustment`
id · code UNIQUE DEFAULT sequence `ADJ-000001` · product_id FK product (intra) · branch_id (logical→branch) · product_batch_id FK NULL · quantity_delta INT CHECK(<>0) · non-blank reason TEXT NOT NULL · created_by (logical→staff) · created_at. BR-064 permits adjustments that write off expired goods. (Every adjustment is audited — P8.)

> **POS sale**: create `customer_order`(order_type POS_PRODUCT/PANTRY) + `order_item` + counter `payment` (P3); on PAID → write `stock_movement(SALE)` + atomically deduct `inventory_stock`/`product_batch` in one transaction. Pantry checks the 06:00–22:00 order-creation window in the application (BR-050). Online payment is unsupported until stock reservation exists.

## Equipment & Maintenance

### `equipment_asset`
| Column | Type | Constraint |
|---|---|---|
| id | BIGINT | PK identity |
| asset_code | VARCHAR(40) | UNIQUE NOT NULL, sequence default `EQA-000001` |
| name | VARCHAR(150) | NOT NULL |
| category | VARCHAR(60) | |
| branch_id | BIGINT | logical ref → branch, NOT NULL |
| room_id | BIGINT | logical ref → branch room, NULL |
| area | VARCHAR(60) | NULL |
| status | VARCHAR(20) | NOT NULL DEFAULT 'ACTIVE', CHECK IN ('ACTIVE','NEED_MAINTENANCE','UNDER_MAINTENANCE','BROKEN','RETIRED') |
| purchase_date | DATE | NULL |
| supplier | VARCHAR(150) | NULL |
| next_maintenance_date | DATE | NULL |
| qr_code | VARCHAR(80) | NULL, partial unique (scan to report) |
| created_at/updated_at | timestamptz | trigger |

### `maintenance_ticket`
id · ticket_code UNIQUE with sequence default `MTK-000001` · equipment_id intra-schema FK · branch_id logical ref · reporter_type CHECK IN ('STAFF','MEMBER') · reported_by BIGINT NOT NULL (logical ref interpreted by reporter_type) · entered_by_staff_id BIGINT NOT NULL (logical ref to the staff data-entry actor) · assigned_to BIGINT logical staff ref NULL · issue_description TEXT NOT NULL · image_url VARCHAR(255) NULL but stores an object key · status CHECK IN ('NEW','ASSIGNED','IN_PROGRESS','WAITING_CUSTOMER','RESOLVED','CLOSED') · priority CHECK IN ('LOW','MEDIUM','HIGH','URGENT') · cost NUMERIC(14,2) NULL · resolution TEXT NULL · resolved_at · created_at/updated_at. `RESOLVED/CLOSED` require resolution + resolved_at; earlier statuses must not have either value.

### `maintenance_history`
id · equipment_id intra-schema FK · ticket_id intra-schema FK NULL · non-blank action VARCHAR(60) · note TEXT · cost NUMERIC(14,2) NULL · performed_by BIGINT logical staff ref NOT NULL · performed_at timestamptz NOT NULL · created_at.

## Race conditions (P7)
- `inventory_stock.quantity>=0` + atomic deduction; `product_batch.quantity>=0`.
- Deferred constraints: batch sum equals aggregate stock; transfer-batch sum equals transfer quantity.
- POS payment idempotency (P3) → avoid double stock deduction.
- `UNIQUE(product_id, branch_id)` for stock.

## Planned migrations
`V018__product_inventory.sql` · `V019__purchase_transfer_adjust.sql` · `V020__equipment_maintenance.sql` · `V046__prepare_inventory_foundation.sql` · `V047__inventory_batch_transfer_adjustment.sql` · `V048__expose_inventory_deferred_constraint_codes.sql` · `V049__inventory_sale_movement_reference.sql` · `V050__prepare_equipment_maintenance.sql`.
