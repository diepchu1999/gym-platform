# Module: Audit

> Bản tiếng Việt (canonical). English: [`../../en/modules/audit.md`](../../en/modules/audit.md).

## Mục đích

Lưu vết bất biến cho các thao tác nhạy cảm để điều tra sự cố, đối soát và kiểm
soát nội bộ. Audit là module xuyên suốt nhưng vẫn chỉ được gọi qua cổng hẹp
`audit.api.AuditRecorder`; module nghiệp vụ không được ghi trực tiếp schema
`audit`.

## Mô hình ghi

- Audit được ghi trong **cùng transaction** với thao tác nghiệp vụ bằng
  `Propagation.MANDATORY`. Nghiệp vụ rollback thì audit tương ứng cũng rollback;
  không tồn tại log nói rằng một thay đổi đã thành công trong khi dữ liệu thật
  không đổi.
- Caller truyền snapshot object có kiểu. Module audit dùng `ObjectMapper` để
  kiểm tra và serialize JSON; caller không tự ghép raw JSON và không dùng
  AOP/reflection để tự động diff object.
- Actor staff lấy từ `StaffPrincipalRef`; actor `SYSTEM` có `actor_id = NULL`.
  `actor_code`, `entity_code` và `branch_id` được snapshot ngay lúc ghi để bản
  ghi vẫn đọc được bằng business code mà không query chéo schema.
- IP được filter HTTP đặt vào `security.api.RequestContextProvider`. Công việc
  nền không có HTTP context thì `ip_address = NULL`.

## Append-only

`audit.audit_log` chỉ cho phép `INSERT`. Trigger
`trg_audit_log_append_only` từ chối tuyệt đối `UPDATE` và `DELETE`, kể cả khi
code Java hoặc câu SQL thủ công cố thực hiện. Không có API sửa/xoá audit.

## Dữ liệu tuyệt đối không ghi

Snapshot audit không được chứa số CCCD, hash định danh, token, secret/password,
dữ liệu thẻ, object key của ảnh CCCD/thẻ sinh viên hay tài liệu hợp đồng. Audit
log tồn tại lâu và có phạm vi đọc rộng hơn dữ liệu giao dịch, vì vậy sao chép dữ
liệu nhạy cảm vào đây sẽ tạo thêm một điểm rò rỉ.

Các nội dung tự do ở bản ghi nghiệp vụ (ví dụ lý do điều chỉnh) chỉ được snapshot
dưới dạng `reasonProvided`; nội dung đầy đủ vẫn nằm ở entity nguồn và tuân theo
quyền đọc của module sở hữu.

## Các thao tác đã ghi ở P8.A

- Duyệt/từ chối/yêu cầu nộp lại KYC và duyệt/từ chối xác minh sinh viên.
- Xác nhận chữ ký hợp đồng, tạo đơn bán gói, xác nhận thanh toán tại quầy.
- Duyệt, từ chối và xác nhận giải ngân trả góp.
- Huỷ booking bởi staff.
- Tạo/đặt hàng/nhận purchase order; tạo/điều phối/hoàn tất/huỷ stock transfer;
  điều chỉnh tồn kho.

Outbox nghiệp vụ vẫn được ghi riêng qua `messaging.api`; audit không thay thế
outbox và outbox không thay thế audit.

## Đọc audit

`GET /api/v1/admin/audit-logs` bắt buộc có `branchCode` và quyền branch-scoped
`AUDIT_VIEW`. Có thể lọc theo `action`, `entityType`, `entityCode`, `actorCode`,
`from`, `to`; kết quả phân trang bằng `count(*) OVER()` và không expose PK.

Không audit mọi request list/detail thông thường. Khi có endpoint xem/tải dữ
liệu nhạy cảm, phải audit truy cập tài liệu KYC, tài liệu hợp đồng và thao tác
export dữ liệu.

## Tests

- `AuditSnapshotPolicyTests`: chặn field nhạy cảm trong snapshot lồng nhau.
- `AuditLogAppendOnlyIntegrationTests`: xác minh `MANDATORY` và trigger
  append-only trên PostgreSQL thật.
- `RequestContextCaptureFilterTests`: IP chỉ tồn tại trong request hiện tại và
  ThreadLocal luôn được dọn.
