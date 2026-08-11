# ADR-0007: Sự kiện bất đồng bộ — Outbox trước, Kafka sau

> Bản tiếng Việt (canonical). English: [`../../en/decisions/adr-0007-use-kafka-event-backbone.md`](../../en/decisions/adr-0007-use-kafka-event-backbone.md).

## Status
Accepted — Outbox và relay polling in-process đã áp dụng; Kafka hoãn lại.

## Bối cảnh
Tác vụ phụ (thông báo, audit, báo cáo, CSKH follow-up) không được gây nguy hiểm cho luồng giao dịch lõi (thanh toán, booking, check-in, quota, kho) — vốn cần nhất quán mạnh ở PostgreSQL. Ta muốn ghi nhận domain event đáng tin cậy ngay từ đầu, nhưng dựng broker Kafka ngay bây giờ tốn chi phí vận hành khi consumer async chưa thực sự cần.

## Quyết định
Áp dụng **Transactional Outbox ngay**: module nghiệp vụ gọi cổng hẹp
`messaging.api.OutboxRecorder`; module `messaging` ghi event vào bảng
`outbox_event` trong cùng transaction DB với thay đổi nghiệp vụ. **Kafka hoãn lại
("later")**: khi cần phát async, thêm **Outbox Relay** (polling trước,
**Debezium CDC** sau) publish event đã commit lên **Kafka** cho consumer
idempotent. Quyết định lõi cần nhất quán vẫn transactional trong PostgreSQL,
không bao giờ đưa vào Kafka.

Từ P9, relay polling chạy **trong cùng deployable Spring Boot**, claim event bằng
PostgreSQL `FOR UPDATE SKIP LOCKED`, rồi gọi consumer qua `EventDispatcher` trung
lập transport. Consumer khử trùng bằng `processed_event` trong cùng transaction
với side effect. Kafka vẫn là bước sau: khi thay transport polling bằng Kafka,
contract consumer và cơ chế idempotency không phải viết lại.

## Hệ quả
Tích cực: event bền vững, side effect async hoạt động trước khi có broker, và
điểm nối dispatcher ổn định giúp thêm Kafka sau không phá consumer. Đánh đổi:
polling tạo tải DB; consumer cần idempotency/dedupe; side effect là nhất quán-cuối.

## Quy tắc
- Ghi `outbox_event` trong **cùng transaction** với thay đổi aggregate (không có event nếu chưa commit).
- Mỗi event có id duy nhất; consumer tương lai khử trùng (bảng idempotency).
- Polling giữ thứ tự trong cùng aggregate; event `FAILED` chỉ chặn aggregate đó.
- Event không có consumer được đóng `PUBLISHED`; consumer thêm sau không tự xử
  lý lại lịch sử, muốn backfill phải có kế hoạch riêng.
- KHÔNG đưa quyết định payment/booking/quota/stock vào eventing — giữ transactional trong PostgreSQL (xem `CLAUDE.md` Race Condition Protection).
- Topic (khi có Kafka) key theo aggregate id để giữ thứ tự; lan truyền trace context qua header (ADR-0008).
- Thay thế cách diễn đạt cũ "Kafka là backbone tức thì".
