# Module: Notification

> Bản tiếng Việt (canonical). English: [`../../en/modules/notification.md`](../../en/modules/notification.md).

## Mục đích

Lưu hàng đợi thông báo bền theo chi nhánh để một worker gửi thật có thể xử lý
sau. P8.E chỉ chịu trách nhiệm ghi, đọc và giữ vòng đời delivery trung thực;
không gọi SMS/email/push/Zalo provider và không có worker gửi.

## Ranh giới với outbox và P9

- Các module nghiệp vụ tiếp tục ghi domain event qua `messaging.api.OutboxRecorder`.
- Module nghiệp vụ không import hoặc gọi `notification.api`.
- P9 sở hữu outbox relay. Relay đọc event đã commit, ánh xạ event thành
  `NotificationRequest`, rồi gọi `notification.api.NotificationRecorder` trong
  một transaction.
- P8.E không consume `messaging.outbox_event`. Không có dispatcher in-process
  tạm thời trong module Notification.

Ranh giới này giữ luồng nghiệp vụ một chiều và tránh để payment, booking, CRM
hoặc module khác phụ thuộc trực tiếp vào cơ chế gửi thông báo.

P9.2 hiện enqueue SMS `PENDING` cho membership activation, booking created,
booking cancelled và booking no-show. Relay không gọi provider và tuyệt đối
không đánh dấu `SENT`; worker gửi thật vẫn là phần việc riêng sau roadmap.

## Mô hình queue

Mỗi message có business code `NTF-000001`, `branch_id` snapshot, member logical
reference tùy chọn, channel, template, JSON payload và thời điểm dự kiến gửi.
API chỉ nhận/trả business code, không expose PK.

```text
PENDING -> SENT
PENDING -> FAILED
SENT, FAILED -> terminal trong phạm vi P8.E
```

- `NotificationRecorder.enqueue(...)` luôn tạo `PENDING` và yêu cầu đang có
  transaction (`Propagation.MANDATORY`).
- Chỉ worker/provider integration thật mới được gọi `markSent`, sau khi provider
  xác nhận gửi thành công. P8.E tuyệt đối không giả lập gửi rồi đánh dấu `SENT`.
- `markSent` và `markFailed` là guarded update `WHERE status='PENDING'`; hai tiến
  trình finalize cùng message thì chỉ một tiến trình thắng.
- `FAILED` bắt buộc có `failed_at`, `last_error` và tăng `retry_count`. Cơ chế
  retry/requeue thật thuộc worker gửi sau này, không nằm trong P8.E.
- Constraint DB ép timestamp/error phải khớp trạng thái, nên chèn hoặc cập nhật
  trực tiếp cũng không thể tạo một message `SENT` giả.

## Phạm vi và quyền

`branch_id` được snapshot lúc enqueue để search và authorization không cần query
chéo schema. Mọi API đọc kiểm `NOTIFICATION_VIEW` tại `branchCode`.

| Quyền | Vai trò |
|---|---|
| `NOTIFICATION_VIEW` | Super Admin, Operation Manager, Branch Manager, Customer Care, Marketing Staff |

## API hiện có

Base path: `/api/v1/admin/notifications`.

- `GET /{notificationCode}`: đọc detail, authorization theo branch snapshot của
  message.
- `GET ?branchCode=...`: search theo member, channel, status và khoảng
  `scheduledAt`; phân trang dùng `count(*) OVER()`.

Không có HTTP endpoint enqueue, send, retry hoặc mark status. Postman P9 kích
hoạt domain event thật, bật relay rồi dùng API đọc để xác nhận message mới vẫn
`PENDING`.

## Kiểm thử trọng yếu

- Enqueue resolve branch/member qua API module và luôn ghi `PENDING`.
- Không thể finalize message đã `SENT/FAILED`; race finalize chỉ một bên thắng.
- DB từ chối `SENT` thiếu `sent_at` và `FAILED` thiếu failure detail.
- Search luôn branch-scoped và response không lộ PK.
