# API bán hàng và kho

> 42 endpoint. Xem quy ước chung tại [README.md](README.md). Giá, giảm giá và tổng tiền luôn do server tính; client không gửi số tiền làm nguồn sự thật.

## Package plan

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/package-plans` | Tìm catalog gói tập và add-on để tư vấn/bán tại quầy. | `STAFF`; không có permission ứng dụng riêng. | BR-001, BR-002, BR-005, BR-025, BR-034 | Bộ lọc hoặc phân trang không hợp lệ. |
| `GET /api/v1/admin/package-plans/{code}` | Xem giá, chu kỳ, loại và quyền lợi một package plan. | `STAFF`; không có permission ứng dụng riêng. | BR-001, BR-002, BR-005 | Plan không tồn tại. |
| `POST /api/v1/admin/package-plans` | Tạo package plan mới trong catalog toàn hệ thống. | `PACKAGE_MANAGE`; global. | BR-001, BR-002, BR-005, BR-025 | Code trùng, loại/chu kỳ/giá/quyền lợi không hợp lệ. |
| `PATCH /api/v1/admin/package-plans/{code}` | Sửa cấu hình package plan; giao dịch cũ giữ snapshot đã bán. | `PACKAGE_MANAGE`; global. | BR-001, BR-002, BR-005 | Plan không tồn tại, code/type bất biến bị vi phạm hoặc cập nhật race. |
| `PATCH /api/v1/admin/package-plans/{code}/active` | Bật/tắt khả năng bán plan mà không xóa lịch sử. | `PACKAGE_MANAGE`; global. | Không có BR riêng. | Plan không tồn tại hoặc trạng thái đã đổi đồng thời. |

## Coupon

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/coupons` | Tìm coupon theo branch, trạng thái, thời gian và phạm vi áp dụng. | `PROMOTION_VIEW`; theo branch. | BR-065 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/coupons/{code}` | Xem cấu hình, hạn mức và số lượt đã dùng của coupon. | `PROMOTION_VIEW`; theo branch coupon. | BR-065 | Coupon không tồn tại hoặc vượt phạm vi branch. |
| `POST /api/v1/admin/coupons` | Tạo coupon với điều kiện, thời gian, hạn mức tổng và hạn mức/member. | `PROMOTION_MANAGE`; theo branch. | BR-065 | Code trùng, thời gian/mức giảm/hạn mức không hợp lệ hoặc branch inactive. |
| `PATCH /api/v1/admin/coupons/{code}` | Sửa coupon chưa bị khóa bởi trạng thái vận hành. | `PROMOTION_MANAGE`; theo branch. | BR-065 | Coupon không tồn tại, update làm sai bất biến hoặc race. |
| `PATCH /api/v1/admin/coupons/{code}/status` | Kích hoạt, tạm dừng hoặc kết thúc coupon theo transition cho phép. | `PROMOTION_MANAGE`; theo branch. | BR-065 | Transition không hợp lệ hoặc coupon đã được thay đổi đồng thời. |

## Tạo và tra cứu đơn hàng

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/orders` | Tìm đơn theo branch, member, loại, trạng thái và thời gian để theo dõi bán hàng. | `ORDER_VIEW`; theo sale branch. | BR-042 đến BR-046, BR-065 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/orders/{orderCode}` | Xem chi tiết đơn, item, giá snapshot và trạng thái thanh toán. | `ORDER_VIEW`; theo sale branch. | BR-042 đến BR-046, BR-065 | Order không tồn tại hoặc vượt phạm vi branch. |
| `POST /api/v1/admin/orders/package-purchase` | Tạo đơn mua gói chính, tính coupon nếu có và provision hợp đồng chờ ký. | `PACKAGE_SELL`; theo sale branch. | BR-001, BR-002, BR-042, BR-043, BR-065 | Member/plan/coupon không hợp lệ, quantity khác 1 hoặc idempotency key xung đột payload. |
| `POST /api/v1/admin/orders/class-pass-purchase` | Tạo đơn mua class pass, không tạo hợp đồng. | `PACKAGE_SELL`; theo sale branch. | BR-025, BR-065 | Plan không phải `CLASS_PASS`, coupon không áp dụng, idempotency conflict hoặc plan inactive. |
| `POST /api/v1/admin/orders/pt-session-purchase` | Tạo đơn mua pass PT theo hạng đã map. | `PACKAGE_SELL`; theo sale branch. | BR-030, BR-034, BR-060, BR-065 | Plan chưa map tier/sai loại, inactive hoặc coupon/idempotency không hợp lệ. |
| `POST /api/v1/admin/orders/private-room-purchase` | Tạo đơn trả phần vượt quota hoặc toàn bộ giá private room đã được booking snapshot. | `PACKAGE_SELL`; theo sale branch/branch booking. | BR-061, BR-062 | Booking không chờ thanh toán, amount/currency không khớp snapshot hoặc đã gắn order. |
| `POST /api/v1/admin/orders/massage-purchase` | Tạo đơn trả phí massage cho VIP hết lượt hoặc member thường. | `PACKAGE_SELL`; theo sale branch/branch booking. | BR-016, BR-063 | Booking không ở `PENDING_PAYMENT`, giá/currency lệch hoặc đã gắn order. |
| `POST /api/v1/admin/orders/pos-purchase` | Bán sản phẩm POS tại quầy; khi thu tiền sẽ trừ tồn atomic. | `POS_SELL`; theo branch bán. | BR-048, BR-049, BR-064 | Sản phẩm inactive/sai branch, giá/currency sai hoặc idempotency conflict. |
| `POST /api/v1/admin/orders/pantry-purchase` | Bán pantry tại quầy trong khung giờ cho phép. | `PANTRY_SELL`; theo branch bán. | BR-048 đến BR-051, BR-064 | Ngoài 06:00-22:00 Asia/Ho_Chi_Minh, sản phẩm không phải pantry/inactive hoặc idempotency conflict. |

## Đối tác và sản phẩm

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/inventory/partners` | Tìm đối tác cung cấp sản phẩm. | `INVENTORY_VIEW`; theo branch request. | BR-047 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/inventory/partners/{partnerCode}` | Xem chi tiết đối tác bằng business code. | `INVENTORY_VIEW`; theo branch request. | BR-047 | Đối tác không tồn tại hoặc thiếu quyền branch. |
| `POST /api/v1/admin/inventory/partners` | Tạo đối tác cung cấp để dùng khi nhập hàng. | `INVENTORY_MANAGE`; theo branch request. | BR-047 | Tên/code trùng, branch inactive hoặc dữ liệu liên hệ không hợp lệ. |
| `GET /api/v1/admin/inventory/products` | Tìm sản phẩm theo SKU, loại, đối tác, trạng thái và tracking batch. | `INVENTORY_VIEW`; theo branch request. | BR-047, BR-051 | Bộ lọc hoặc branch không hợp lệ. |
| `GET /api/v1/admin/inventory/products/{productSku}` | Xem giá bán, currency, loại và cấu hình batch của sản phẩm. | `INVENTORY_VIEW`; theo branch request. | BR-047, BR-051 | SKU không tồn tại hoặc thiếu quyền branch. |
| `POST /api/v1/admin/inventory/products` | Tạo sản phẩm do gym quản lý, gắn đối tác nếu có. | `INVENTORY_MANAGE`; theo branch request. | BR-047, BR-051 | SKU/tên trùng, partner không tồn tại hoặc giá/type không hợp lệ. |

## Tồn kho, lô và sổ cái

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/inventory/stock` | Xem tồn aggregate theo sản phẩm và branch. | `INVENTORY_VIEW`; theo branch tồn kho. | BR-048, BR-049 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/inventory/batches` | Xem các lô, số lượng và hạn dùng tại một branch. | `INVENTORY_VIEW`; theo branch. | BR-048, BR-051, BR-064 | Branch/sản phẩm không hợp lệ. |
| `GET /api/v1/admin/inventory/stock-movements` | Tra sổ cái tăng giảm tồn để audit và đối soát. | `INVENTORY_VIEW`; theo branch. | BR-048, BR-049 | Bộ lọc thời gian/loại movement không hợp lệ. |

## Nhập hàng

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/inventory/purchase-orders` | Tìm phiếu nhập theo branch, đối tác và trạng thái. | `INVENTORY_VIEW`; theo branch nhận hàng. | BR-047, BR-048 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/inventory/purchase-orders/{purchaseOrderCode}` | Xem item, tiền server tính và trạng thái phiếu nhập. | `INVENTORY_VIEW`; theo branch. | BR-047, BR-048 | Phiếu không tồn tại hoặc vượt scope. |
| `POST /api/v1/admin/inventory/purchase-orders` | Lập phiếu nhập `DRAFT` với item và line amount server tính. | `INVENTORY_MANAGE`; theo branch nhận. | BR-047, BR-048 | Partner/product không hợp lệ, sản phẩm lặp dòng hoặc amount/currency sai bất biến. |
| `POST /api/v1/admin/inventory/purchase-orders/{purchaseOrderCode}/order` | Xác nhận đã đặt hàng với đối tác, `DRAFT -> ORDERED`. | `INVENTORY_MANAGE`; theo branch. | BR-047 | Phiếu không còn `DRAFT` hoặc đã thay đổi đồng thời. |
| `POST /api/v1/admin/inventory/purchase-orders/{purchaseOrderCode}/receive` | Nhận hàng một lần; cộng counter, batch nếu có và ghi movement `IMPORT` cùng transaction. | `INVENTORY_MANAGE`; theo branch. | BR-047 đến BR-049, BR-051 | Phiếu không `ORDERED`, nhận lần hai, thông tin batch thiếu/sai hoặc bất biến batch-stock lệch. |

## Chuyển và điều chỉnh tồn

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/inventory/stock-transfers` | Tìm phiếu chuyển kho theo branch nguồn/đích và trạng thái. | `INVENTORY_VIEW`; theo branch truy vấn. | BR-048, BR-064 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/inventory/stock-transfers/{transferCode}` | Xem chi tiết transfer và allocation theo batch. | `INVENTORY_VIEW`; cần quyền tại branch liên quan. | BR-048, BR-064 | Transfer không tồn tại hoặc vượt scope. |
| `POST /api/v1/admin/inventory/stock-transfers` | Lập transfer `DRAFT`; hàng chưa bị trừ khi mới tạo. | `INVENTORY_MANAGE`; theo branch nguồn, branch đích chỉ được kiểm tra đang active. | BR-048, BR-064 | Cùng branch, destination inactive, product/quantity hoặc batch allocation không hợp lệ. |
| `POST /api/v1/admin/inventory/stock-transfers/{transferCode}/dispatch` | Xuất hàng khỏi branch nguồn, trừ stock/batch và ghi `TRANSFER_OUT`. | `INVENTORY_MANAGE`; theo branch nguồn. | BR-048, BR-049, BR-064 | Không đủ tồn, batch hết hạn, allocation lệch hoặc transfer không `DRAFT`. |
| `POST /api/v1/admin/inventory/stock-transfers/{transferCode}/complete` | Nhận hàng tại branch đích, cộng stock/batch và ghi `TRANSFER_IN`. | `INVENTORY_MANAGE`; theo branch đích. | BR-048, BR-049 | Transfer không `IN_TRANSIT`, dữ liệu batch không nhất quán hoặc đã hoàn tất. |
| `POST /api/v1/admin/inventory/stock-transfers/{transferCode}/cancel` | Hủy transfer đang vận chuyển và trả hàng về nguồn bằng movement `RETURN`. | `INVENTORY_MANAGE`; theo branch nguồn. | BR-048, BR-049 | Transfer đã `COMPLETED`/đã hủy hoặc restoration stock thất bại. |
| `GET /api/v1/admin/inventory/stock-adjustments` | Tìm phiếu điều chỉnh tồn theo branch/trạng thái. | `INVENTORY_VIEW`; theo branch. | BR-048, BR-064 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/inventory/stock-adjustments/{adjustmentCode}` | Xem lý do và delta của một điều chỉnh tồn. | `INVENTORY_VIEW`; theo branch. | BR-048, BR-064 | Phiếu không tồn tại hoặc vượt scope. |
| `POST /api/v1/admin/inventory/stock-adjustments` | Điều chỉnh tăng/giảm tồn với lý do bắt buộc; được phép loại bỏ lô hết hạn. | `INVENTORY_MANAGE`; theo branch. | BR-048, BR-049, BR-064 | Tồn sẽ âm, reason thiếu, batch allocation lệch hoặc bất biến batch-stock không khớp. |
