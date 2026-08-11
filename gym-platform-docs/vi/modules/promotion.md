# Module: Promotion / Coupon

> Bản tiếng Việt (canonical). English: [`../../en/modules/promotion.md`](../../en/modules/promotion.md).

## Mục đích

Quản lý catalog coupon và chốt giá giảm tại thời điểm tạo order mà không cho
client gửi tiền. Module promotion sở hữu giới hạn sử dụng, reservation 30 phút
và eligibility của coupon; module payment vẫn sở hữu order và thanh toán.

## Tác nhân và quyền

- `PROMOTION_VIEW`: Super Admin, Operation Manager, Branch Manager, Marketing
  Staff, Sales, Receptionist.
- `PROMOTION_MANAGE`: Super Admin, Operation Manager, Marketing Staff.
- Áp coupon không có permission riêng; endpoint bán hàng tiếp tục dùng permission
  của loại order (`PACKAGE_SELL`, `POS_SELL`, `PANTRY_SELL`, ...).
- Catalog là dữ liệu toàn hệ thống nhưng role Marketing Staff được gán theo chi
  nhánh. Vì vậy API catalog nhận `authorizationBranchCode` làm ngữ cảnh RBAC và
  audit; giá trị này không biến coupon thành coupon riêng của chi nhánh.

## Luồng áp mã

1. Endpoint tạo order nhận `couponCode` tùy chọn, không nhận subtotal, discount
   hay total từ client.
2. Payment tính subtotal từ item và gọi `promotion.api.CouponApplication`.
3. Promotion khóa coupon, lazy-release reservation hết hạn, kiểm status/thời
   gian/scope/student verification/usage limit/per-member limit rồi giữ một lượt
   trong 30 phút.
4. Promotion trả snapshot `subtotal/discount/total`; payment ghi snapshot vào
   order và tiếp tục contract/payment bằng đúng total đã giảm.
5. Thanh toán thành công claim reservation và tăng `used_count` nguyên tử trong
   cùng transaction kích hoạt order. Claim fail làm toàn bộ payment rollback.

BR-065: reservation hết hạn hoặc order bị huỷ trước thanh toán thì lượt được
nhả, nhưng order cũ không còn được thanh toán với giá đã giảm. Lễ tân phải tạo
order mới hoặc áp lại mã nếu còn lượt. Không tự đổi order cũ về giá gốc. Giới
hạn 30 phút chỉ thuộc reservation, không tạo trạng thái EXPIRED cho order.

Lượt đã `CONSUMED` không được nhả sau refund toàn phần hay một phần. API release
chỉ claim dòng còn `RESERVED`, vì vậy replay/callback/refund không thể giảm
`used_count` hoặc dùng lại mã đã tiêu thụ.

## Coupon sinh viên

Eligibility đọc qua `kyc.api.KycDirectory.isStudentVerificationApproved` tại
thời điểm tạo order và được snapshot vào redemption. Không dùng
`member.is_student` vì cờ đó không tự tắt khi giấy xác minh hết hạn.

## Phạm vi

- `PACKAGE`: package chính, class pass, PT session pass.
- `POS`: POS product và pantry.
- `ALL`: hợp của `PACKAGE` và `POS`.
- Private room và massage chưa thuộc scope coupon. Hai vertical này snapshot giá
  dịch vụ/entitlement riêng; mở giảm giá cho chúng cần quyết định sản phẩm rõ
  ràng và cập nhật contract tiền tương ứng.

## Race và idempotency

- Coupon row lock tuần tự hóa các request cùng mã; điều kiện reserve vẫn nằm ở
  DB nên hai member giành lượt cuối chỉ có một người thắng.
- `per_member_limit` đếm cả lượt đã consume và reservation còn hiệu lực.
- `UNIQUE(coupon_id, order_id)` chặn replay một order tạo redemption thứ hai.
- Fingerprint order chứa coupon code đã chuẩn hóa; cùng idempotency key nhưng đổi
  coupon trả `409`.
- Scheduler dọn reservation theo batch bằng `FOR UPDATE SKIP LOCKED`; lazy
  cleanup bảo đảm hệ thống không phụ thuộc scheduler để cấp lại lượt hết hạn.

## Audit

Ghi audit trong cùng transaction cho tạo, sửa, pause/activate coupon và mọi lần
áp mã thành công. Snapshot dùng business code và dữ liệu giá, không chứa secret
hay dữ liệu định danh nhạy cảm.

## API admin

- `POST /api/v1/admin/coupons`
- `PATCH /api/v1/admin/coupons/{code}`
- `PATCH /api/v1/admin/coupons/{code}/status`
- `GET /api/v1/admin/coupons/{code}`
- `GET /api/v1/admin/coupons`

Các API tạo order hiện hữu nhận thêm `couponCode` tùy chọn ở những scope được
hỗ trợ; không có endpoint riêng để client tự tính giá.
