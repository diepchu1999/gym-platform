# Hướng dẫn Bảo mật

> Bản tiếng Việt (canonical). English: [`../../en/architecture/security-guideline.md`](../../en/architecture/security-guideline.md).

## Xác thực
Dùng xác thực dựa trên JWT/session theo quyết định kiến trúc cuối (xem ADR-0006: Keycloak).

Tách user account khỏi member profile và staff profile.

## Phân quyền
Dùng RBAC theo phạm vi chi nhánh.

Ví dụ:
- Super Admin truy cập mọi chi nhánh.
- Branch Manager chỉ truy cập chi nhánh được gán.
- Receptionist tạo member, bán gói, check-in khách, và bán POS tại chi nhánh được gán.
- PT xem lịch và khách của mình.
- PT không thấy ai đã đánh giá mình.
- Manager thấy tác giả đánh giá để xử lý nội bộ.

### Quy ước migration permission

- Mỗi migration tạo permission **MỚI** phải grant tường minh permission đó cho
  `SUPER_ADMIN` trong cùng migration. `CROSS JOIN` ở `V005` chỉ phủ các permission
  đã tồn tại tại thời điểm `V005` chạy; nó không tự phủ permission thêm sau này.
- Migration backfill có thể dùng `CROSS JOIN` toàn bộ permission catalog với role
  `SUPER_ADMIN` và `ON CONFLICT DO NOTHING`, nhưng không thay thế quy ước grant
  tại migration tạo permission.

### Checklist AI ĐỌC / AI GHI cho endpoint mới

Trước khi chốt permission của mỗi endpoint:

- **AI ĐỌC:** liệt kê các role thực tế phải xem được dữ liệu của endpoint.
- **AI GHI:** liệt kê riêng các role được tạo, sửa, chuyển trạng thái hoặc thực
  hiện hành động nhạy cảm; không mặc định quyền đọc đồng nghĩa quyền ghi.
- Đối chiếu cả hai danh sách với actor/use case trong `modules/*.md`; xác nhận
  migration grant đủ role nghiệp vụ và luôn bao gồm `SUPER_ADMIN` cho permission
  mới.

## Dữ liệu nhạy cảm
Dữ liệu nhạy cảm:
- Số CCCD.
- Ảnh CCCD.
- Ảnh thẻ sinh viên.
- Dữ liệu thanh toán.
- Dữ liệu hợp đồng.
- Tác giả đánh giá.

Quy tắc:
- Không expose dữ liệu nhạy cảm cho vai trò không có quyền.
- Lưu file ở object storage với truy cập private.
- Dùng signed URL cho truy cập tạm thời nếu cần.
- Che CCCD trong hầu hết response UI.
- Audit mọi hành động duyệt/từ chối KYC.
- Audit snapshot tuyệt đối không chứa CCCD/hash, token, secret/password, dữ liệu
  thẻ hoặc object key của tài liệu nhạy cảm. Chỉ truyền object có kiểu qua
  `audit.api.AuditRecorder`, không ghép raw JSON.
- Đọc audit bắt buộc `AUDIT_VIEW` theo `branchCode`. Không audit mọi list/detail
  thông thường; audit các lần xem/tải tài liệu KYC, tài liệu hợp đồng và export
  dữ liệu khi các endpoint đó được triển khai.
- Không lưu CCCD đầy đủ. Dùng HMAC-SHA256 với `KYC_IDENTITY_PEPPER` cố định để
  phát hiện trùng; pepper là secret vĩnh viễn, không commit/log/rotate tùy tiện.
- Nếu pepper bị lộ, CCCD 12 chữ số vẫn có thể bị brute-force, vì vậy phải quản lý
  pepper như credential production.

## Bảo mật QR
- QR token nên hết hạn trong 30–60 giây.
- QR token nên gồm nonce hoặc định danh dùng-một-lần.
- Phát QR tại quầy yêu cầu `CHECKIN_SUPPORT` theo `branchCode`.
- PostgreSQL guarded atomic update là chốt duy nhất đánh dấu nonce đã dùng; Redis
  không lưu/xóa nonce.
- Policy deny không consume token và không để lại duplicate lock.
- Chặn quét trùng trong 3–5 phút.
- Không nhúng dữ liệu nhạy cảm của member trực tiếp vào QR.

## Bảo mật Thanh toán
- Xác minh chữ ký callback khi nhà cung cấp hỗ trợ.
- Dùng idempotency theo provider transaction id/order code.
- Không bao giờ xử lý cùng một payment callback hai lần.
- Audit hoàn tiền và xác nhận thanh toán thủ công.

## Upload File
- Validate loại và kích thước file.
- Lưu metadata file gốc.
- Quét file nếu hạ tầng hỗ trợ.
- Không bao giờ expose path lưu trữ thô ra public.
