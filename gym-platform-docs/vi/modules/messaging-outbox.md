# Module: Messaging / Outbox Relay

> Bản tiếng Việt (canonical). English: [`../../en/modules/messaging-outbox.md`](../../en/modules/messaging-outbox.md).

## Mục đích

Module `messaging` ghi domain event cùng transaction nghiệp vụ và chuyển event
đã commit tới consumer bất đồng bộ. P9.1 xây relay polling và API vận hành; P9.2
thêm consumer notification/CRM thật.

## Luồng relay

```text
business transaction -> outbox_event PENDING
relay claim (SKIP LOCKED) -> EventDispatcher -> consumer
processed_event + side effect cùng transaction -> PUBLISHED
failure -> rollback -> transaction mới ghi backoff hoặc FAILED
```

- Thứ tự toàn cục là best-effort theo `(occurred_at,id)`; trong cùng aggregate
  là strict. Event `FAILED` chặn event sau của chính aggregate đó, không chặn
  aggregate khác.
- Tối đa 5 lần thử. Lỗi payload/version là permanent. `FAILED` là dead-letter
  cho đến khi Super Admin retry thủ công.
- Event không có consumer được `PUBLISHED`. Consumer bổ sung về sau không nhận
  event lịch sử; backfill phải là thao tác riêng.
- V056 đóng backlog cũ thành `PUBLISHED` không dispatch để tránh phát thông báo
  trễ khi rollout trên môi trường đã có dữ liệu.
- Scheduler vẫn mặc định tắt sau P9.2. Chỉ bật bằng
  `OUTBOX_RELAY_ENABLED=true` sau khi đúng phiên bản có consumer đã được deploy;
  cách fail-closed này tránh rollout lệch phiên bản âm thầm đóng event mà chưa
  tạo side effect.

## Consumer P9.2

| Consumer | Event | Side effect |
|---|---|---|
| `notification.membership-activated.v1` | `MembershipActivated` | enqueue SMS `MEMBERSHIP_ACTIVATED` |
| `notification.booking-lifecycle.v1` | `BookingCreated` | enqueue SMS `BOOKING_CREATED` |
| `notification.booking-lifecycle.v1` | `BookingCancellationRecorded` | enqueue SMS `BOOKING_CANCELLED` |
| `notification.booking-lifecycle.v1` | `BookingNoShowRecorded` | enqueue SMS `BOOKING_NO_SHOW` |
| `crm.booking-no-show.v1` | `BookingNoShowRecorded` | tạo task `NO_SHOW_CALL` chưa gán tại chi nhánh |

Mỗi consumer deserialize payload vào record v1 riêng, kiểm field bắt buộc rồi
resolve logical reference qua API module. Version/payload sai hoặc reference đã
mất là lỗi permanent: không tạo notification/task thiếu ngữ cảnh. Marker
`processed_event` và side effect nằm trong cùng transaction; unique constraint
CRM theo event/booking là lớp idempotency thứ hai.

`PaymentPaid` v1 cố ý chưa có consumer: payload giữa các loại order chưa đồng
nhất và chưa đủ member/branch. TODO: phát contract v2 đầy đủ trước khi nối
notification; không query chéo schema hoặc suy đoán từ payload v1.

## API và quyền

Base path `/api/v1/admin/outbox-events`.

| API | Permission |
|---|---|
| `GET /summary`, `GET /`, `GET /{eventId}` | `OUTBOX_VIEW`: Super Admin, Operation Manager |
| `POST /{eventId}/retry` | `OUTBOX_RETRY`: Super Admin |

API không trả raw payload, database PK hoặc aggregate ID. Retry chỉ áp dụng từ
`FAILED -> PENDING`, reset retry count và được audit không kèm payload.

## Vận hành

- Mặc định `OUTBOX_RELAY_ENABLED=false`. Sau khi deploy P9.2, cấu hình
  `OUTBOX_RELAY_ENABLED=true` rồi theo dõi summary và log relay.
- Theo dõi summary: `dueCount` tăng liên tục báo relay không chạy;
  `failedCount` tăng báo contract hoặc logical reference lỗi.
- Xem `lastError` đã làm sạch, sửa nguyên nhân rồi mới retry. Không retry hàng
  loạt nếu chưa hiểu lỗi vì strict aggregate ordering sẽ tiếp tục giữ event sau.
