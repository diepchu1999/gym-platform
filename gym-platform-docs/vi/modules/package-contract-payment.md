# Module: Package + Contract + Payment

> Bản tiếng Việt (canonical). English: [`../../en/modules/package-contract-payment.md`](../../en/modules/package-contract-payment.md).

## Mục đích
Quản lý các gói, membership của member, tạo/kích hoạt hợp đồng, thanh toán, hoàn tiền, và luồng trả góp qua nhà cung cấp.

## Tác nhân
- Member
- Receptionist
- Accountant
- Branch Manager
- Super Admin

## Loại gói
- Trial 7 ngày.
- Gói tháng.
- Gói quý.
- Gói năm.
- Gói VIP.
- Gói sinh viên.
- Group class pass.
- Buổi/gói PT.
- Gói massage trả phí.
- Booking trả phí thêm cho private room.

## Quy tắc nghiệp vụ
- Gói tập chính dùng được trên mọi chi nhánh.
- Gói tháng/quý/năm check-in không giới hạn.
- Hợp đồng không cần quản lý duyệt.
- Hợp đồng active sau khi khách xác nhận/ký và thanh toán hợp lệ.
- Trả góp chỉ áp dụng gói quý/năm.
- Trả góp do nhà cung cấp tài chính xử lý.
- Payment callback phải idempotent.

## Trạng thái Contract
DRAFT, PENDING_SIGNATURE, ACTIVE, EXPIRED, TERMINATED, CANCELLED, SUSPENDED

Trong Chặng A, ký hợp đồng chỉ set `signed_at` bằng guarded update khi
`status='PENDING_SIGNATURE' AND signed_at IS NULL`; status vẫn là
`PENDING_SIGNATURE`. `signed_at IS NOT NULL` có nghĩa **đã ký, đang chờ thanh
toán**. Chặng B chỉ chuyển contract sang `ACTIVE` sau khi payment hợp lệ.
`effective_from` và `effective_to` vẫn `NULL` trong Chặng A; Chặng B mới thiết lập
khi kích hoạt.

## Trạng thái Payment
UNPAID, PENDING_PAYMENT, PAID, FAILED, EXPIRED, REFUNDED, PARTIALLY_REFUNDED

## Trạng thái Installment
DRAFT, SUBMITTED, PENDING_PROVIDER_APPROVAL, APPROVED, REJECTED, CANCELLED, DISBURSED

`APPROVED` chỉ xác nhận nhà cung cấp đã duyệt hồ sơ; tiền chưa về gym và không
kích hoạt dịch vụ. Chỉ `DISBURSED` mới được coi là thanh toán hợp lệ. Action
`APPROVED -> DISBURSED` tạo payment `INSTALLMENT` ở `PAID`, sau đó dùng cùng
chuỗi kích hoạt với thanh toán tại quầy/online.

## Trường dữ liệu gợi ý

Package Plan:
- id, code, name, package_type, duration_days, price, is_vip, is_student_only, is_active

Contract:
- id, contract_code, member_id, package_plan_id, sale_branch_id, status, signed_at, effective_from, effective_to, total_amount

Order:
- id, order_code, member_id, branch_id, order_type, status, total_amount

Payment:
- id, order_id, payment_method, payment_status, provider, provider_transaction_id, amount, paid_at

Installment Application:
- id, order_id, provider, status, provider_application_code, submitted_at, approved_at, rejected_reason

## Gợi ý API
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

## Contract triển khai Chặng A: Contract + Order
- Một request mua gói tạo `customer_order`, một `customer_order_item` và
  `contract` trong cùng transaction. Module `payment` gọi cổng hẹp
  `contract.api.ContractProvisioning`, không ghi trực tiếp schema `contract`.
- Chỉ nhận `memberCode`, `branchCode`, `packagePlanCode`, `quantity=1`. Giá,
  `line_amount`, `total_amount` và currency là dữ liệu server-side lấy từ
  `membership.package_plan`; client không thể quyết định tiền.
- Items được batch insert. Order được tính lại `total_amount=SUM(line_amount)` và
  chỉ guarded transition `DRAFT -> PENDING_PAYMENT` khi total còn nhất quán và
  contract đã được gắn.
- Header `Idempotency-Key` là bắt buộc. Fingerprint SHA-256 được tạo từ bốn trường
  nghiệp vụ đã trim: member code, branch code, package-plan code và quantity;
  không hash raw JSON. Cùng key + cùng fingerprint trả lại order đã tạo, cùng key
  + payload khác trả 409; unique partial index là chốt cho request concurrent.
- Code `CTR-*` và `ORD-*` do PostgreSQL sequence/default sinh.
- Package purchase chỉ hỗ trợ `MONTHLY`, `QUARTERLY`, `YEARLY`, `VIP`, `STUDENT`;
  `TRIAL` và add-on đi qua luồng riêng. Gói `STUDENT` hoặc `is_student_only=true`
  yêu cầu student verification `APPROVED` và chưa hết hạn, đọc trực tiếp qua
  `kyc.api` chứ không tin cờ `member.is_student`.
- Ghi order/tạo contract/ký dùng `PACKAGE_SELL` tại sale branch. Đọc detail/search
  dùng `ORDER_VIEW`; grant cho Super Admin, Operation Manager, Branch Manager,
  Accountant, Receptionist và Sales.
- Chặng A không tạo payment/membership và không kích hoạt contract. Đường tạo
  membership trực tiếp đã được đóng ở Chặng B.
- TODO(P8 audit): ghi actor cho tạo đơn và xác nhận chữ ký.

## Contract triển khai Chặng B: Payment + Kích hoạt
- Thanh toán tại quầy, callback online hợp lệ và trả góp đã `DISBURSED` cùng gọi
  một chuỗi transaction: payment `PAID` -> order `PAID` -> contract `ACTIVE` ->
  membership `ACTIVE` -> member `ACTIVE`.
- Contract phải có `signed_at`, amount/currency luôn đối chiếu với snapshot của
  order trong DB; client/callback không quyết định số tiền.
- Callback online xác thực HMAC trên raw bytes trước khi parse JSON. Replay hợp
  lệ trả lại kết quả cũ; unique/guarded SQL giữ việc kích hoạt exactly-once.
- Hồ sơ trả góp chỉ được tạo và giải ngân cho package `QUARTERLY`/`YEARLY` có
  `installment_allowed=true`. Mỗi transition là action riêng bằng guarded update;
  không có setter status tổng quát.
- `INSTALLMENT_CREATE` dùng cho tạo/submit; `INSTALLMENT_MANAGE` dùng cho bước
  chờ nhà cung cấp, approve/reject và disburse, luôn scope theo branch của order.
- `POST /api/v1/admin/memberships` đã bị xoá. Admin cũng không thể chuyển
  membership `PENDING_PAYMENT -> ACTIVE`; chỉ các cổng provisioning hẹp sau trial
  hoặc payment hợp lệ được phép kích hoạt.
- Trong cùng transaction, payment/contract/membership ghi event vào module
  `messaging` qua `OutboxRecorder`. Giai đoạn này chỉ ghi outbox `PENDING`, chưa
  có relay/Kafka.
- Private-room payment dùng order type `PRIVATE_ROOM`, không có contract, với
  đúng một item `SESSION` trỏ booking. Amount/currency lấy từ snapshot do module
  private room sở hữu; payment đối chiếu lại qua `privateroom.api` trước khi nhận
  tiền. Kích hoạt hợp lệ chuyển reservation quota sang used rồi xác nhận booking
  trong cùng transaction; replay callback không lặp hai thao tác này.

## Phiếu hoàn tiền thủ công (P11)

- Booking giữ sự thật về quyết định interruption; payment chỉ tạo refund qua
  cổng hẹp sau khi interruption đã được guarded sang `APPROVED`.
- Một interruption chỉ tạo tối đa một refund nhờ unique
  `source_interruption_code`. Refund cấp order và phân bổ số tiền vào một hoặc
  nhiều payment đã nhận; cả refund `PENDING` lẫn `COMPLETED` đều chiếm phần tiền
  còn có thể hoàn, nên không thể duyệt vượt số tiền thực thu.
- Trả góp chỉ được hoàn khi hồ sơ đã `DISBURSED`. Nếu không đủ toàn bộ số tiền
  cần hoàn, transaction duyệt rollback và interruption vẫn `PENDING_APPROVAL`;
  hệ thống không tự hạ số tiền.
- Quản lý duyệt và kế toán chi là hai vai trò khác nhau. Kế toán trả tiền mặt hoặc
  chuyển khoản ngoài hệ thống, rồi đánh dấu refund `COMPLETED` với ghi chú bắt
  buộc. Constraint DB cấm người duyệt tự hoàn tất cùng phiếu.
- `FAILED` được giữ cho workflow xử lý thất bại trong tương lai và chưa có action
  sử dụng ở P11.

API vận hành:
- `GET /api/v1/admin/refunds?branchCode=...&status=PENDING&page=1&size=20`
- `GET /api/v1/admin/refunds/{refundCode}`
- `POST /api/v1/admin/refunds/{refundCode}/complete`

## Edge cases
- Payment callback đến hai lần.
- Hợp đồng đã ký nhưng thanh toán fail.
- Nhà cung cấp tài chính từ chối trả góp.
- Member mua gói năm bằng trả góp.
- Member cố trả góp cho gói tháng.
- Hoàn tiền sau khi hủy booking.

## Tests
- Mua gói thanh toán đủ.
- Kích hoạt hợp đồng sau thanh toán.
- Từ chối trả góp cho gói tháng.
- Xử lý payment callback trùng an toàn.
- Tạo bản ghi hoàn tiền.
