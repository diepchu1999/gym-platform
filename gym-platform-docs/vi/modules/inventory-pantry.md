# Module: Product Inventory + Pantry

> Bản tiếng Việt (canonical). English: [`../../en/modules/inventory-pantry.md`](../../en/modules/inventory-pantry.md).

## Mục đích

Quản lý danh mục đối tác/sản phẩm, tồn kho theo chi nhánh, sổ cái biến động kho,
nhập hàng, bán POS và bán pantry. Module sở hữu schema `inventory`; module
`equipment` là bounded context độc lập và không phụ thuộc inventory.

## Tác nhân và permission

- `INVENTORY_VIEW`: Super Admin, Operation Manager, Branch Manager,
  Receptionist, Accountant và Partner Manager.
- `INVENTORY_MANAGE`: Super Admin, Operation Manager, Branch Manager và Partner
  Manager.
- `POS_SELL`: Super Admin, Branch Manager và Receptionist.
- `PANTRY_SELL`: Super Admin, Branch Manager và Receptionist.

Docs cũ gọi actor quản lý kho là "Inventory Staff" nhưng catalog role hiện chưa
có role đó. `PARTNER_MANAGER` là vai gần nhất; không tự tạo role mới khi chưa có
quyết định nghiệp vụ.

## Mốc P7.A — Inventory Foundation

P7.A hiện thực:

- Danh mục `product_partner` và `product`.
- Tồn hiện tại theo `(product, branch)` trong `inventory_stock`.
- Sổ cái bất biến `stock_movement`.
- Purchase order `DRAFT -> ORDERED -> RECEIVED`.
- Search phân trang cho catalog, PO, stock và movement.

Business code do PostgreSQL sequence + `DEFAULT` sinh:

- Product partner: `PAR-000001`.
- Product SKU: `SKU-000001`.
- Purchase order: `PO-000001`.
- Stock transfer: `TRF-000001`.
- Stock adjustment: `ADJ-000001`.

Client không gửi các code này và API không expose PK. `product_type` là nguồn sự
thật duy nhất để nhận biết `GYM_SUPPORT`, `SUPPLEMENT` và `PANTRY`; cột
`is_pantry` đã bị xoá để tránh hai nguồn sự thật.

## Counter và sổ cái

`inventory_stock.quantity` là nguồn sự thật vận hành cho tồn hiện tại và chốt
race. `stock_movement` là sổ cái bất biến phục vụ audit/đối soát. Mọi action thay
đổi tồn phải cập nhật counter và thêm movement trong **cùng transaction** qua
write port hẹp theo ý định; không có setter quantity tổng quát.

Với sản phẩm `track_batch=true`, `product_batch` là chi tiết authoritative và
`inventory_stock` là aggregate bắt buộc bằng tổng quantity của các lô tại cùng
chi nhánh. Constraint trigger deferred kiểm bất biến này tại lúc commit, nhờ đó
một transaction có thể sửa batch, stock và ledger theo thứ tự rõ ràng nhưng
không thể commit trạng thái dở dang. Sản phẩm `track_batch=false` không được có
dòng batch.

Schema inventory dùng các constraint trigger `DEFERRABLE INITIALLY DEFERRED`
`ck_batch_stock_consistency`, `ck_stock_transfer_batch_total` và
`ck_untracked_transfer_has_no_batches`. Chúng được đánh giá lúc **COMMIT**, không
phải ngay tại câu `INSERT`/`UPDATE`; vì vậy Java service có thể chạy xong nhưng
transaction vẫn thất bại khi rời khỏi `@Transactional`. Khi điều tra lỗi commit,
phải kiểm tra các trigger trong migration inventory dù không thấy câu kiểm tra
tương ứng trong Java. `RestExceptionHandler` nhận exception bên ngoài transaction
proxy, sau rollback sẽ dùng resolver của inventory để tra business code và trả
thông báo có SKU/branch/transfer thay vì chuỗi integrity chung.

Quy ước dấu:

- `IMPORT`, `TRANSFER_IN`, `RETURN`: quantity dương.
- `SALE`, `TRANSFER_OUT`: quantity âm.
- `ADJUSTMENT`: dương hoặc âm nhưng không được bằng 0.

DB constraint khóa quy ước này. Mỗi movement từ một business action có
`reference_type` + `reference_id`; unique index chống action replay ghi ledger
hai lần. Movement `SALE` còn snapshot `reference_code` là business code của
order. Nhờ đó inventory không cần JOIN sang schema payment để hiển thị nguồn của
movement. P8 sẽ mirror các action nhạy cảm sang `audit_log`; P7 chỉ ghi outbox qua
`messaging.api`.

### Đối soát

Khi nghi ngờ counter và ledger lệch nhau, chạy:

```bash
docker exec -i gym-platform-postgres \
  psql -U gym -d gym_platform \
  < gym-platform-api/src/main/resources/sql/inventory/reconcile_stock_ledger.sql
```

Truy vấn dùng `FULL JOIN`, nên bắt được stock không có ledger, ledger không có
stock và batch không có stock. Kết quả rỗng nghĩa là counter khớp tổng movement;
với sản phẩm theo lô, counter đồng thời khớp tổng batch. Không tự sửa dữ liệu từ
kết quả này; phải điều tra action gây lệch và xử lý bằng adjustment/audit phù
hợp.

## Nhập hàng

1. Tạo PO `DRAFT` cho một active partner và một branch active.
2. Client gửi product SKU, quantity và unit cost của từng dòng; không gửi
   `line_amount` hoặc `total_amount`.
3. Server tính line amount và tổng PO, đồng thời kiểm mọi product thuộc đúng
   partner.
4. Action `order` guarded `DRAFT -> ORDERED`; chưa tác động stock.
5. Action `receive` claim guarded `ORDERED -> RECEIVED` trước khi ghi stock.
6. Item không theo lô được nhận như P7.A. Item theo lô bắt buộc gửi các phân bổ
   `productSku`, `batchNo`, `expiryDate`, `quantity`; tổng phân bổ phải đúng bằng
   quantity của item. Server upsert từng batch, sau đó một SQL CTE cập nhật
   `inventory_stock` và thêm đúng một movement `IMPORT` tham chiếu PO item.
7. Tất cả chạy trong một transaction. Claim thất bại hoặc bất kỳ item nào lỗi sẽ
   rollback cả trạng thái, counter và ledger. Hai request receive đồng thời chỉ
   một request thắng.

`batchNo` là duy nhất theo `(product, branch)`. Nhận thêm cùng batch chỉ hợp lệ
khi `expiryDate` khớp chính xác, kể cả trường hợp cả hai cùng `NULL`.

## Mốc P7.B — Inventory Operations

### Hạn dùng và FEFO

BR-064 chặn bán, chuyển kho và cấp phát từ batch có `expiry_date` trước ngày
giao dịch theo `Asia/Ho_Chi_Minh`. Batch hết hạn đúng hôm nay vẫn dùng được;
`expiry_date=NULL` nghĩa là không có hạn. Khi xuất hàng, batch được khoá bằng
`FOR UPDATE` và chọn theo `expiry_date ASC NULLS LAST, id ASC`; `id` là tie-break
ổn định. P7.C dùng cùng thứ tự này cho bán POS/pantry.

Adjustment nhằm huỷ bỏ hàng hết hạn **không** áp expiry gate. Nhân viên vẫn phải
chỉ rõ batch và reason để đưa hàng hết hạn ra khỏi tồn.

Để chủ động tìm lô đã hết hạn nhưng vẫn còn tồn trước khi khách hỏi mua, chạy:

```bash
docker exec -i gym-platform-postgres \
  psql -U gym -d gym_platform \
  < gym-platform-api/src/main/resources/sql/inventory/list_expired_batches_with_stock.sql
```

Đây là truy vấn vận hành chỉ đọc. Việc huỷ hàng vẫn phải đi qua stock adjustment
có reason, không được sửa trực tiếp quantity của batch hoặc stock.

### Chuyển kho

1. Tạo `DRAFT`: chưa tác động tồn; người tạo phải có `INVENTORY_MANAGE` tại
   chi nhánh nguồn.
2. `DRAFT -> IN_TRANSIT`: chi nhánh nguồn atomic trừ stock, ghi
   `TRANSFER_OUT`; sản phẩm theo lô đồng thời được cấp phát FEFO và lưu từng dòng
   trong `stock_transfer_batch`. Hàng đang vận chuyển không thuộc tồn khả dụng
   của chi nhánh nào.
3. `IN_TRANSIT -> COMPLETED`: người nhận phải có `INVENTORY_MANAGE` tại chi
   nhánh đích; hệ thống cộng đúng các batch snapshot, cộng aggregate và ghi
   `TRANSFER_IN`.
4. Huỷ `DRAFT` không tác động tồn. Huỷ `IN_TRANSIT` trả đúng batch về nguồn, cộng
   aggregate và ghi `RETURN`. `COMPLETED` là terminal và không thể huỷ; sai sót
   phải dùng reverse transfer hoặc adjustment có reason.

Claim trạng thái và guarded stock update bảo đảm hai phiếu giành lượng tồn cuối
chỉ một phiếu thắng. Deferred constraint còn kiểm tổng batch detail của một
transfer theo lô phải đúng bằng quantity của phiếu.

### Điều chỉnh tồn

Adjustment nhận `productSku`, `branchCode`, `quantityDelta` khác 0 và reason bắt
buộc. Sản phẩm theo lô còn bắt buộc `batchNo`; `expiryDate` được dùng khi tạo lô
mới hoặc đối chiếu lô hiện có. Batch (nếu có), aggregate stock, bản ghi
`stock_adjustment` và movement `ADJUSTMENT` được sửa trong một transaction với
guard không cho batch hay stock xuống dưới 0. P8 sẽ mirror action này sang
`audit_log`; P7.B đã ghi outbox.

## API P7.A–P7.C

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

Mọi request nhận `branchCode` hoặc resolve branch sở hữu từ PO, rồi gate bằng
permission branch-scoped. Search dùng `count(*) OVER()`.

## Mốc P7.C — POS/Pantry Sale

1. Client tạo order `POS_PRODUCT` hoặc `PANTRY` bằng member code, branch code và
   danh sách product SKU + quantity. Client **không gửi giá**. Inventory đọc giá,
   currency và loại sản phẩm hiện tại rồi payment snapshot `unit_price`,
   `line_amount`, `total_amount` vào order.
2. Order đi tới `PENDING_PAYMENT` nhưng chưa trừ kho và không giữ hàng. Giá/currency
   đã snapshot không bị tính lại khi thanh toán; product phải vẫn active, đúng loại
   và currency hiện tại phải khớp order.
3. Chỉ `COUNTER_CASH` hoặc `COUNTER_CARD` được phép. Trong cùng transaction,
   payment và order được guarded chuyển sang `PAID`, inventory trừ stock rồi ghi
   movement `SALE` âm. Nếu tồn vừa hết, toàn bộ payment/order/stock rollback.
4. Sản phẩm không theo lô trừ trực tiếp aggregate bằng `quantity >= requested`.
   Sản phẩm theo lô khoá và trừ FEFO các batch chưa hết hạn, sau đó trừ aggregate
   và ghi ledger; deferred trigger khóa bất biến tổng batch bằng aggregate tại
   commit.
5. Pantry chỉ được **tạo order** trong `[06:00, 22:00)` theo
   `Asia/Ho_Chi_Minh`. Quy tắc không áp cho `POS_PRODUCT`; counter payment hợp lệ
   sau đó không fail chỉ vì đồng hồ đã qua 22:00.

P7.C cố ý không hỗ trợ online payment và không có stock reservation. Chỉ thêm
atomic decrement ở callback là không đủ: provider có thể đã thu tiền đúng lúc
stock vừa hết. Muốn bán online phải bổ sung vòng đời reservation tồn kho trước,
không được mở nhánh callback dựa trên implementation counter hiện tại.

## Tests trọng yếu

- PO chỉ nhận được từ `ORDERED` và không thể nhận lần hai.
- Counter và movement IMPORT được ghi cùng action/transaction.
- Tổng batch luôn bằng aggregate stock cho sản phẩm `track_batch=true`.
- Batch hết hạn bị chặn ở đường issue/transfer nhưng vẫn write-off được bằng
  adjustment có reason.
- Hai transfer giành tồn cuối chỉ một transfer vào được `IN_TRANSIT`.
- Hai counter payment giành sản phẩm cuối chỉ một payment được commit; tồn cuối
  bằng 0 và không âm.
- Sale theo lô trừ lô có hạn gần nhất trước, đặt lô không hạn ở cuối.
- Pantry kiểm đúng cửa sổ nửa mở `[06:00, 22:00)` khi tạo order; POS không bị áp
  cửa sổ này.
- Stock không âm; biên low-stock được đánh giá nhất quán.
- Mọi read/write bị giới hạn theo branch permission.
