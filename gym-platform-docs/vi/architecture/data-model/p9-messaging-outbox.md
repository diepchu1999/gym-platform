# P9 — Messaging: Transactional Outbox + Relay idempotent

Nguồn: ADR-0007 (Outbox now / Kafka later), `solution-architecture.md` §7.

## Phạm vi
`outbox_event`, relay polling trong process và `processed_event` để khử trùng
consumer. `EventDispatcher` độc lập transport là điểm nối để thay polling bằng
Kafka sau mà không viết lại consumer nghiệp vụ.

## `outbox_event`
| Cột | Kiểu | Ràng buộc | Ghi chú |
|---|---|---|---|
| id | BIGINT | PK identity | thứ tự ghi |
| event_id | UUID | NOT NULL DEFAULT gen_random_uuid(), UNIQUE | định danh toàn cục (pgcrypto, V001) |
| aggregate_type | VARCHAR(40) | NOT NULL | 'payment','booking','contract',... |
| aggregate_id | BIGINT | NOT NULL | id aggregate (key để giữ thứ tự theo Kafka sau) |
| event_type | VARCHAR(60) | NOT NULL | 'PaymentPaid','BookingConfirmed',... |
| payload | JSONB | NOT NULL | dữ liệu sự kiện |
| occurred_at | timestamptz | NOT NULL DEFAULT now() | |
| status | VARCHAR(15) | NOT NULL DEFAULT 'PENDING', CHECK IN ('PENDING','PUBLISHED','FAILED') | |
| published_at | timestamptz | NULL | |
| retry_count | INT | NOT NULL DEFAULT 0 | |
| next_attempt_at | timestamptz | NOT NULL DEFAULT now() | thời điểm retry gần nhất có thể claim |
| last_attempt_at | timestamptz | NULL | lần dispatch gần nhất |
| failed_at | timestamptz | NULL | thời điểm vào dead-letter |
| last_error | TEXT | NULL | lỗi vận hành đã làm sạch, không chứa payload |
| created_at | timestamptz | NOT NULL DEFAULT now() | |

- **Quy tắc cốt lõi**: ghi `outbox_event` **trong cùng transaction** với thay đổi nghiệp vụ (không có event nếu chưa commit).
- Index partial `(next_attempt_at, occurred_at, id) WHERE status='PENDING'` cho
  polling; index aggregate giữ thứ tự trong cùng aggregate.
- Relay ưu tiên toàn cục theo `(occurred_at, id)` và claim bằng
  `FOR UPDATE SKIP LOCKED`. Event sau của cùng `(aggregate_type, aggregate_id)`
  chỉ được claim khi không còn event `PENDING/FAILED` cũ hơn. Một aggregate lỗi
  không chặn aggregate khác.
- Dispatch + claim `processed_event` + side effect chạy trong cùng transaction.
  `UNIQUE(consumer_name,event_id)` làm callback lặp không tạo side effect lần hai.
- Thành công đặt `PUBLISHED`. Lỗi transient retry tối đa 5 lần với exponential
  backoff; lỗi payload/version hoặc đủ 5 lần vào `FAILED`. Ghi failure chạy ở
  transaction mới sau khi transaction side effect đã rollback.
- Event không có consumer được đặt `PUBLISHED`, không nằm `PENDING` vô hạn.
  **Hệ quả:** thêm consumer mới sau này không tự phát lại event cũ đã
  `PUBLISHED`; nếu cần backfill phải có kế hoạch riêng, có phạm vi và idempotency.
- Scheduler mặc định tắt (`OUTBOX_RELAY_ENABLED=false`) kể cả sau P9.2 và chỉ
  được bật bằng cấu hình sau khi đúng phiên bản consumer đã deploy. Điều này
  tránh rollout lệch phiên bản đóng event như event không có consumer.
- **Sau đó**: có thể thay transport relay bằng Debezium CDC + Kafka; consumer
  vẫn phải idempotent.

## Cutover V056

Khi triển khai relay lên môi trường đã chạy, V056 đánh dấu toàn bộ backlog
`PENDING` có trước migration thành `PUBLISHED` mà không dispatch. Mục đích là
không gửi SMS/email hoặc tạo task CSKH trễ cho booking, payment và dữ liệu test
đã xảy ra nhiều ngày trước. Relay chỉ xử lý event phát sinh sau cutover.

## `processed_event` (idempotency consumer)
id · consumer_name VARCHAR(60) NOT NULL · event_id UUID NOT NULL · processed_at timestamptz NOT NULL DEFAULT now().
- `UNIQUE(consumer_name, event_id)` → một consumer chỉ tạo side effect một lần.
  Marker phải được chèn trong cùng transaction với side effect; transaction lỗi
  thì cả marker và side effect cùng rollback.

Tên consumer có version, ví dụ `notification.membership-activated.v1`, để thay
contract có chủ đích thay vì âm thầm đổi cách hiểu payload.

## Vì sao tách "now/later"
- `outbox_event` đảm bảo **không mất sự kiện** ngay cả khi chưa dựng Kafka.
- Khi cần async backbone, chỉ thêm relay + consumer, **không sửa** logic nghiệp vụ lõi.
- Quyết định lõi (payment/booking/quota/stock) vẫn transactional ở PostgreSQL — Kafka chỉ chở sự kiện kết quả.

## API vận hành

Base path `/api/v1/admin/outbox-events`:

- `GET /summary`, `GET /`, `GET /{eventId}` yêu cầu `OUTBOX_VIEW`.
- `POST /{eventId}/retry` chỉ nhận event `FAILED`, reset chu kỳ retry bằng guarded
  update và yêu cầu `OUTBOX_RETRY`.
- Response không trả raw payload, database PK hay aggregate ID nội bộ. Retry được
  audit nhưng snapshot audit cũng không chứa payload hoặc nội dung lỗi.

## Migration

- `V025__outbox.sql`: `outbox_event`, `processed_event`.
- `V056__outbox_relay_foundation.sql`: cutover, retry metadata, index relay và
  permission vận hành.
- `V057__outbox_consumers_foundation.sql`: CRM no-show task chưa gán, snapshot
  booking code và unique idempotency theo event/booking.
