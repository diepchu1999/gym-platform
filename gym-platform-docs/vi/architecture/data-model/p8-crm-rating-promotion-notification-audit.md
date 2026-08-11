# P8 — CRM, Rating, Promotion, Notification, Report, Audit

Nguồn: `modules/crm-customer-care.md`, `business/domain-map.md`, `business-rules.md`, `status-flow.md`.

## Phạm vi
CRM: `lead`, `care_task`, `care_note`, `ticket`. Rating: `rating`. Promotion: `coupon`, `coupon_redemption`, `campaign`, `referral`. Notification: `notification_message`. Report: views (không bảng gốc). Audit: `audit_log`.

## CRM / Customer Care

### `lead`
id · code UNIQUE DEFAULT `CRL-` sequence · branch_id logical ref branch · full_name · phone · email NULL · source · interested_branch_id logical ref branch · interested_service · status CHECK IN ('NEW','CONTACTED','INTERESTED','VISITED','TRIAL_REGISTERED','CONVERTED','LOST') · assigned_to logical ref staff NULL · next_follow_up_at timestamptz NULL · converted_member_id logical ref member NULL · created_at/updated_at.
- `CONVERTED` bắt buộc có `converted_member_id`; các trạng thái khác bắt buộc để NULL. Chuyển đổi chỉ từ `TRIAL_REGISTERED`, guarded tại DB và ghi audit.

### `care_task`
id · task_code UNIQUE DEFAULT `CCT-` sequence · branch_id logical ref branch · member_id logical ref member NULL · lead_id FK nội bộ NULL · task_type CHECK IN ('TRIAL_FOLLOWUP','NO_SHOW_CALL','RENEWAL','COMPLAINT_FOLLOWUP','WELCOME') · related_booking_id logical ref booking NULL · assigned_to logical ref staff NOT NULL · due_at timestamptz NOT NULL · status CHECK IN ('OPEN','IN_PROGRESS','DONE','CANCELLED') · result TEXT · note TEXT · created_at/updated_at.
- P8.D chỉ tạo `NO_SHOW_CALL` thủ công. Tự sinh task từ booking `NO_SHOW` chờ outbox relay P9; booking không gọi ngược CRM.

### `care_note` (timeline hội viên)
id · note_code UNIQUE DEFAULT `CCN-` sequence · branch_id logical ref branch · member_id logical ref member · author_staff_id logical ref staff NOT NULL · note_type VARCHAR(40) · note TEXT · created_at.

### `ticket` (khiếu nại/hỗ trợ/refund request)
id · ticket_code UNIQUE DEFAULT `CRT-` sequence · member_id logical ref member NULL · branch_id logical ref branch NOT NULL · category VARCHAR(60) · priority CHECK IN ('LOW','MEDIUM','HIGH','URGENT') · status CHECK IN ('NEW','ASSIGNED','IN_PROGRESS','WAITING_CUSTOMER','RESOLVED','CLOSED') · assigned_to logical ref staff NULL · description TEXT · resolution TEXT · created_at/updated_at.
- Assignment, progress, wait/resume, resolve và close là các guarded action riêng. Close được ghi audit.

## Rating / Feedback

### `rating`
id · subject_type CHECK IN ('PT','CLASS','BRANCH','SERVICE','EQUIPMENT','SUPPORT') · subject_id BIGINT · author_member_id logical ref member · booking_id logical ref booking NULL · branch_id logical ref branch · rating SMALLINT CHECK (1..5) · comment TEXT · author_visible_to_subject BOOLEAN NOT NULL DEFAULT false · created_at.
- `rating.rating` là nguồn sự thật duy nhất; P8.B xoá `pt.pt_rating` để không có hai bảng cùng sở hữu đánh giá PT.
- PT bắt buộc có `booking_id`, mỗi booking PT chỉ có tối đa một rating và `author_visible_to_subject=false` được ép ở DB.
- `RATING_VIEW` chỉ đọc điểm/nội dung. Endpoint riêng có `RATING_VIEW_AUTHOR` mới batch-resolve danh tính member và mỗi lần đọc này phải ghi audit.
- Đường submit PT qua cổng nội bộ chỉ chấp nhận booking đã `COMPLETED`, đúng member và đúng trainer do `pt.api` xác nhận. HTTP submit chờ epic member authentication.

## Promotion / Coupon

### `coupon`
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK identity |
| code | VARCHAR(40) | UNIQUE NOT NULL |
| name | VARCHAR(150) | |
| discount_type | VARCHAR(10) | CHECK IN ('PERCENT','FIXED') |
| discount_value | NUMERIC(14,2) | CHECK (>=0) |
| applies_to | VARCHAR(20) | CHECK IN ('PACKAGE','POS','ALL') |
| is_student_discount | BOOLEAN | DEFAULT false |
| valid_from / valid_to | timestamptz | |
| usage_limit | INT | NULL |
| used_count | INT | NOT NULL DEFAULT 0, CHECK (used_count>=0) |
| per_member_limit | INT | DEFAULT 1 |
| status | VARCHAR(20) | CHECK IN ('ACTIVE','PAUSED','EXPIRED') |
| created_at/updated_at | timestamptz | trigger |
- `used_count` chỉ đếm lượt đã `CONSUMED`; lượt đang giữ được đếm từ
  `coupon_redemption` để không bán vượt `usage_limit`.
- Áp coupon khóa dòng coupon, dọn reservation hết hạn rồi tạo reservation bằng
  điều kiện `usage_limit` và `per_member_limit` trong transaction hiện tại. Hai
  request giành lượt cuối chỉ có một request thắng.

### `coupon_redemption`
id · coupon_id FK nội bộ · member_id logical ref member · order_id logical ref
payment.customer_order · status CHECK IN ('RESERVED','CONSUMED','RELEASED') ·
reserved_at · expires_at · consumed_at NULL · released_at NULL · subtotal_amount ·
discount_amount · total_amount · currency · order_type ·
student_eligibility_verified · created_at · `UNIQUE(coupon_id, order_id)`.
- `RESERVED` giữ lượt tối đa 30 phút. Lazy cleanup trước lần áp kế tiếp và
  scheduler `FOR UPDATE SKIP LOCKED` chuyển reservation hết hạn sang `RELEASED`;
  việc này không đổi trạng thái hay làm hết hạn order.
- Thanh toán claim `RESERVED -> CONSUMED` và tăng `coupon.used_count` bằng một
  câu SQL CTE nguyên tử. Reservation hết hạn/released làm payment fail với hướng
  dẫn tạo order mới hoặc áp lại mã; hệ thống không tự tính lại giá gốc.
- Release chỉ tác động `RESERVED`. Lượt đã `CONSUMED` không được trả lại khi
  hoàn tiền toàn phần hoặc một phần.
- Coupon sinh viên snapshot kết quả xác minh tại lúc tạo order nhưng eligibility
  được đọc từ student verification còn hiệu lực qua `kyc.api`, không dùng
  `member.is_student`.

### Snapshot giá trên `payment.customer_order`
`subtotal_amount` là tổng item trước giảm giá; `discount_amount` là mức giảm đã
snapshot; `total_amount = subtotal_amount - discount_amount` được ép bằng CHECK.
Fingerprint idempotency chứa coupon code đã chuẩn hóa nên cùng key nhưng đổi mã
không thể replay thành cùng order.

Phạm vi catalog hiện hữu: `PACKAGE` áp cho package chính, class pass và PT
session pass; `POS` áp cho POS product và pantry; `ALL` là hợp của hai nhóm này.
Private room và massage chưa thuộc scope coupon vì giá dịch vụ và entitlement
được chốt ở vertical booking riêng; muốn mở phải có quyết định scope rõ ràng,
không chỉ thêm một field vào request.

### `campaign`
id · code UNIQUE · name · type · start_at · end_at · status CHECK IN ('DRAFT','RUNNING','ENDED').

### `referral`
id · referrer_member_id FK · referred_member_id FK · status CHECK IN ('PENDING','REWARDED','VOID') · reward NUMERIC(14,2) NULL · created_at. `UNIQUE(referred_member_id)` (1 người chỉ được giới thiệu 1 lần).

## Notification

### `notification_message`
id · message_code UNIQUE (`NTF-`) · branch_id logical ref · member_id logical ref
NULL · channel CHECK IN ('EMAIL','SMS','PUSH','ZALO') · template_code NOT NULL ·
payload JSONB NOT NULL · status CHECK IN ('PENDING','SENT','FAILED') ·
scheduled_at · sent_at · failed_at · retry_count INT DEFAULT 0 · last_error ·
created_at · updated_at.
- P8.E là hàng đợi bền, không có sender/worker và không consume outbox.
- P9 sở hữu outbox relay và gọi `notification.api.NotificationRecorder`; các
  module nghiệp vụ chỉ ghi outbox và không import Notification.
- Constraint lifecycle ép `SENT` phải có `sent_at`, `FAILED` phải có
  `failed_at/last_error`, còn `PENDING` không được có dữ liệu kết quả gửi.
- Xem chi tiết tại [`../../modules/notification.md`](../../modules/notification.md).

## Report / Analytics
- Không có bảng gốc mới. Dùng **read-only query/SQL view** trên các bảng nghiệp vụ (doanh thu, booking, PT, tồn kho, conversion).
- Khi Kafka có (later): bảng **projection** riêng do consumer cập nhật (eventual consistency). Thiết kế khi triển khai.

## Audit

### `audit_log` (append-only — KHÔNG xoá, theo CLAUDE.md)
| Cột | Kiểu | Ràng buộc |
|---|---|---|
| id | BIGINT | PK identity |
| actor_type | VARCHAR(10) | CHECK IN ('STAFF','MEMBER','SYSTEM') |
| actor_id | BIGINT | NULL |
| actor_code | VARCHAR(60) | Business code snapshot, NOT NULL |
| action | VARCHAR(60) | NOT NULL |
| entity_type | VARCHAR(60) | NOT NULL |
| entity_id | BIGINT | NULL |
| entity_code | VARCHAR(80) | Business code snapshot, NOT NULL |
| branch_id | BIGINT | Logical ref, NULL cho action toàn cục |
| before_data | JSONB | NULL |
| after_data | JSONB | NULL |
| ip_address | VARCHAR(45) | NULL |
| created_at | timestamptz | NOT NULL DEFAULT now() |
- Ghi cho hành động nhạy cảm: contract, payment, refund, package activation, permission change, KYC approval, inventory adjustment (domain-map Audit Log).
- Snapshot dùng business code và không chứa CCCD/hash, token, secret, dữ liệu thẻ hoặc object key tài liệu nhạy cảm.
- Index: `(entity_type, entity_id)`, `(actor_type, actor_id)`, `(created_at)`,
  `(branch_id, created_at DESC, id DESC)`, entity code và actor code.
- Trigger DB từ chối tuyệt đối `UPDATE/DELETE`; module chỉ ghi trong cùng
  transaction nghiệp vụ qua `audit.api.AuditRecorder`.

## Migration dự kiến
`V021__crm.sql` · `V022__rating_promotion.sql` · `V023__notification.sql` ·
`V024__audit.sql` · `V051__audit_foundation.sql` · `V052__rating_foundation.sql` ·
`V053__promotion_coupon_foundation.sql` · `V054__crm_foundation.sql` ·
`V055__notification_queue_foundation.sql`.
