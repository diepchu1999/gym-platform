# P7 — Inventory / POS / Pantry / Equipment & Maintenance

Nguồn: `modules/inventory-pantry.md`, `equipment-maintenance.md`, `business-rules.md` (BR-047…054, BR-064).

## Phạm vi
Inventory/POS: `product_partner`, `product`, `inventory_stock`, `stock_movement`, `product_batch`, `purchase_order(+item)`, `stock_transfer(+batch)`, `stock_adjustment`.
Pantry: dùng lại `product` (type PANTRY) + `product_batch`. POS sale dùng lại `order`/`order_item` (P3).
Equipment: `equipment_asset`, `maintenance_ticket`, `maintenance_history`.

## ERD
```mermaid
erDiagram
    product_partner ||--o{ product : supplies
    product ||--o{ inventory_stock : stocked
    branch_branch ||--o{ inventory_stock : at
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
id · sku UNIQUE DEFAULT sequence `SKU-000001` · name · category · product_type CHECK IN ('GYM_SUPPORT','SUPPLEMENT','PANTRY') · partner_id FK NULL · price NUMERIC(14,2) · currency · track_batch BOOLEAN DEFAULT false · active BOOLEAN · created_at/updated_at. `product_type` là nguồn sự thật duy nhất để phân loại pantry; không có cột `is_pantry` song song.

### `inventory_stock` (tồn theo chi nhánh — BR-048)
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK identity |
| product_id | BIGINT | FK product |
| branch_id | BIGINT | FK branch_branch |
| quantity | INT | NOT NULL DEFAULT 0, **CHECK (quantity>=0)** |
| low_stock_threshold | INT | DEFAULT 0 |
| version | BIGINT | NOT NULL DEFAULT 0 |
| created_at/updated_at | timestamptz | trigger |
- `UNIQUE(product_id, branch_id)`.
- **Trừ kho atomic (BR-049)**: `UPDATE inventory_stock SET quantity=quantity-:q WHERE product_id=:p AND branch_id=:b AND quantity>=:q;` (0 dòng ⇒ `OUT_OF_STOCK`).

### `stock_movement` (sổ cái)
id · product_id FK · branch_id FK · movement_type CHECK IN ('IMPORT','SALE','TRANSFER_IN','TRANSFER_OUT','ADJUSTMENT','RETURN') · quantity INT (có dấu) · reference_type · reference_id · reference_code NULL · created_by FK staff · created_at. `IMPORT`/`TRANSFER_IN`/`RETURN` mang dấu dương; `SALE`/`TRANSFER_OUT` mang dấu âm; `ADJUSTMENT` có thể mang hai dấu nhưng không được bằng 0. Counter và movement phải được cập nhật trong cùng transaction. `SALE` snapshot business code của order vào `reference_code` để tránh JOIN chéo schema payment.

### `product_batch` (pantry hạn dùng/lô — BR-051)
id · product_id FK · branch_id FK · batch_no · expiry_date DATE · quantity INT CHECK(>=0) · created_at/updated_at. `UNIQUE(product_id, branch_id, batch_no)`. Trừ theo batch atomic theo FEFO (`expiry_date ASC NULLS LAST, id ASC`). Deferred constraint bắt tổng batch bằng `inventory_stock` khi `track_batch=true`.

### `purchase_order` + `purchase_order_item`
purchase_order: id · po_code UNIQUE DEFAULT sequence `PO-000001` · partner_id FK · branch_id FK · status CHECK IN ('DRAFT','ORDERED','RECEIVED','CANCELLED') · total_amount · created_at/updated_at.
purchase_order_item: id · purchase_order_id FK · product_id FK · quantity CHECK(>0) · unit_cost · line_amount.

### `stock_transfer`
id · code UNIQUE DEFAULT sequence `TRF-000001` · product_id FK · from_branch_id FK · to_branch_id FK (CHECK from<>to) · quantity CHECK(>0) · status CHECK IN ('DRAFT','IN_TRANSIT','COMPLETED','CANCELLED') · created_by · dispatched_at/completed_at/cancelled_at · created_at/updated_at.

### `stock_transfer_batch`
id · stock_transfer_id FK · source_batch_id FK · batch_no snapshot · expiry_date snapshot · quantity CHECK(>0) · created_at · UNIQUE(stock_transfer_id, source_batch_id). Với transfer theo lô đã dispatch, tổng detail phải bằng quantity của transfer.

### `stock_adjustment`
id · code UNIQUE DEFAULT sequence `ADJ-000001` · product_id FK · branch_id FK · product_batch_id FK NULL · quantity_delta INT CHECK(<>0) · reason TEXT NOT NULL không rỗng · created_by FK staff · created_at. Adjustment huỷ hàng hết hạn được phép theo BR-064. (Mọi điều chỉnh ghi audit — P8.)

> **POS sale**: tạo `order`(order_type POS_PRODUCT/PANTRY) + `order_item` + counter `payment` (P3); khi PAID → ghi `stock_movement(SALE)` + atomic trừ `inventory_stock`/`product_batch` trong 1 transaction. Pantry kiểm giờ tạo order 06:00–22:00 ở application (BR-050). Online payment chưa hỗ trợ vì chưa có stock reservation.

## Equipment & Maintenance

### `equipment_asset`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK identity |
| asset_code | VARCHAR(40) | UNIQUE NOT NULL, DEFAULT sequence `EQA-000001` |
| name | VARCHAR(150) | NOT NULL |
| category | VARCHAR(60) | |
| branch_id | BIGINT | logical ref → branch, NOT NULL |
| room_id | BIGINT | logical ref → branch room, NULL |
| area | VARCHAR(60) | NULL |
| status | VARCHAR(20) | NOT NULL DEFAULT 'ACTIVE', CHECK IN ('ACTIVE','NEED_MAINTENANCE','UNDER_MAINTENANCE','BROKEN','RETIRED') |
| purchase_date | DATE | NULL |
| supplier | VARCHAR(150) | NULL |
| next_maintenance_date | DATE | NULL |
| qr_code | VARCHAR(80) | NULL, unique partial (quét báo hỏng) |
| created_at/updated_at | timestamptz | trigger |

### `maintenance_ticket`
id · ticket_code UNIQUE DEFAULT sequence `MTK-000001` · equipment_id FK nội bộ · branch_id logical ref · reporter_type CHECK IN ('STAFF','MEMBER') · reported_by BIGINT NOT NULL (logical ref theo reporter_type) · entered_by_staff_id BIGINT NOT NULL (logical ref staff nhập dữ liệu) · assigned_to BIGINT logical ref staff NULL · issue_description TEXT NOT NULL · image_url VARCHAR(255) NULL nhưng lưu object key · status CHECK IN ('NEW','ASSIGNED','IN_PROGRESS','WAITING_CUSTOMER','RESOLVED','CLOSED') · priority CHECK IN ('LOW','MEDIUM','HIGH','URGENT') · cost NUMERIC(14,2) NULL · resolution TEXT NULL · resolved_at · created_at/updated_at. `RESOLVED/CLOSED` bắt buộc có resolution + resolved_at; các trạng thái trước đó chưa được có hai giá trị này.

### `maintenance_history`
id · equipment_id FK nội bộ · ticket_id FK nội bộ NULL · action VARCHAR(60) không rỗng · note TEXT · cost NUMERIC(14,2) NULL · performed_by BIGINT logical ref staff NOT NULL · performed_at timestamptz NOT NULL · created_at.

## Race-condition (P7)
- `inventory_stock.quantity>=0` + atomic trừ; `product_batch.quantity>=0`.
- Deferred constraint: tổng batch bằng aggregate stock; tổng transfer batch bằng quantity phiếu.
- Payment POS idempotent (P3) → tránh trừ kho 2 lần.
- `UNIQUE(product_id, branch_id)` cho tồn.

## Migration dự kiến
`V018__product_inventory.sql` · `V019__purchase_transfer_adjust.sql` · `V020__equipment_maintenance.sql` · `V046__prepare_inventory_foundation.sql` · `V047__inventory_batch_transfer_adjustment.sql` · `V048__expose_inventory_deferred_constraint_codes.sql` · `V049__inventory_sale_movement_reference.sql` · `V050__prepare_equipment_maintenance.sql`.
