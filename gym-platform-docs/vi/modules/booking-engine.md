# Module: Booking Engine

> Bản tiếng Việt (canonical). English: [`../../en/modules/booking-engine.md`](../../en/modules/booking-engine.md).

## Mục đích
Cung cấp logic booking dùng chung cho PT, group class, private room và massage.

## Loại booking
- PT
- GROUP_CLASS
- PRIVATE_ROOM
- MASSAGE

## Quy tắc nghiệp vụ chung
- Tài nguyên không được double-book.
- Member không được đặt các dịch vụ trùng giờ.
- Booking trả phí bắt đầu ở PENDING_PAYMENT.
- Booking miễn phí/quota có thể vào thẳng CONFIRMED.
- Khách hủy ít nhất 10 giờ trước giờ bắt đầu để được hoàn tiền/buổi/quota.
- Hủy trong vòng 10 giờ không hoàn, trừ khi do phía gym.
- Nếu khách không đến, CSKH gọi và giữ chỗ tối đa 30 phút.
- Sau 30 phút không đến, booking chuyển NO_SHOW.
- Khách phải đặt trước ít nhất 30 phút so với giờ bắt đầu (BR-055).
- Buổi đã check-in mà dừng giữa chừng tuân theo BR-056…059; mặc định không hoàn,
  hai ngoại lệ hoàn 100% phải chờ quản lý chi nhánh duyệt.

## Trạng thái chung
- DRAFT
- PENDING_PAYMENT
- CONFIRMED
- WAITING_CUSTOMER_CONFIRMATION
- CHECKED_IN
- IN_PROGRESS
- COMPLETED
- ABORTED
- CANCELLED
- NO_SHOW
- EXPIRED
- REFUNDED

## Trường dữ liệu gợi ý

Booking:
- id, booking_code, booking_type, member_id, branch_id, resource_type, resource_id, start_time, end_time, status, payment_status, used_quota_type, used_quota_amount, cancellation_reason, no_show_at, created_at

Booking Hold:
- id, booking_id, expires_at, status

Booking Event:
- id, booking_id, event_type, actor_id, note, created_at

Resource Slot:
- `released_at IS NULL` nghĩa là tài nguyên vẫn đang được giữ.
- `CANCELLED`, `NO_SHOW`, `EXPIRED`, `ABORTED` đặt `released_at` thay vì xoá dòng, để vừa
  nhả tài nguyên vừa giữ lịch sử có cấu trúc.

Booking Interruption:
- Là nhật ký nhiều dòng theo booking, không giới hạn một interruption mỗi buổi.
- Lưu reason, resolution, approval status, restoration eligibility, tài nguyên
  cũ/mới và nhân viên ghi nhận.
- `approval_status` khai sẵn `NOT_REQUIRED`, `PENDING_APPROVAL`, `APPROVED`,
  `REJECTED`. P11 cung cấp hàng chờ branch-scoped và action guarded để quản lý
  duyệt hoặc từ chối; một interruption chỉ được quyết định một lần.

## Hold chờ thanh toán
- Thời lượng server-side: `BOOKING_PAYMENT_HOLD_DURATION=PT15M`; client không
  được truyền hoặc override.
- `expires_at = min(now + holdDuration, start_time)`: hold tuyệt đối không sống
  quá giờ bắt đầu của booking. Booking đặt sát giờ có hold rất ngắn và có thể
  hết hạn trước khi thanh toán; đây là hành vi đúng, không kéo dài hold qua
  `start_time`.
- `BOOKING_MIN_LEAD_TIME=PT30M` thực thi luật nghiệp vụ BR-055: khách phải đặt
  trước ít nhất 30 phút. Giá trị do server quản lý; client không được override.
- Scheduler batch dùng `FOR UPDATE SKIP LOCKED`; create flow cũng lazy-release
  hold hết hạn đang chặn đúng tài nguyên trước khi insert slot mới.

## Lifecycle và restoration
- `WAITING_CUSTOMER_CONFIRMATION` là bước tùy chọn. `CONFIRMED` có thể chuyển
  thẳng `NO_SHOW` khi đạt `start_time + 30 phút`.
- `CANCELLED`, `NO_SHOW`, `EXPIRED`, `ABORTED` release slot trong cùng transaction và ghi
  `booking_event`.
- Huỷ và interruption ghi snapshot `restorationEligible`, `refundEligible`,
  `quotaRestorationEligible`; P11 dùng đúng snapshot này khi duyệt, không tính
  lại policy.
- `CHECKED_IN`/`IN_PROGRESS -> ABORTED` không tự hoàn quyền lợi. Hai trường hợp
  BR-058 ở `PENDING_APPROVAL` chỉ phục hồi sau khi được duyệt; từ chối không phục
  hồi gì.
- Chấn thương nặng do lỗi nhân viên và sự cố cơ sở vật chất tạo
  `REFUND_PENDING/PENDING_APPROVAL`. PT bận mà không có người thay tạo
  `COMPENSATION_PENDING/NOT_REQUIRED`; khách tự dừng/lý do khác tạo `NONE`.
- Đổi tài nguyên do `TRAINER_EMERGENCY` nhả slot cũ và cấp slot mới cho
  `[now, end_time)` trong cùng transaction. Booking giữ nguyên trạng thái và
  interruption ghi `RESOURCE_REASSIGNED`; `ex_resource_overlap` trả 409 khi tài
  nguyên mới đang bận.

## Read model
- Detail trả booking, hold, resource slots và timeline event; không trả internal
  member/branch ID.
- Search dùng offset pagination và `count(*) OVER()`; hỗ trợ lọc theo branch,
  member, loại booking, trạng thái, khoảng thời gian và tài nguyên.
- Calendar bắt buộc `fromTime`/`toTime`, chọn các booking giao với khoảng
  `[fromTime, toTime)` và hỗ trợ cùng bộ lọc nghiệp vụ.
- Cả ba API đọc đều yêu cầu `BOOKING_VIEW` tại branch. Member refs và resource
  slots được load theo batch để tránh N+1.

## API
- `POST /api/v1/admin/bookings`: staff tạo booking trả phí ở
  `PENDING_PAYMENT`; request không được tự khai payment/quota/status.
- `GROUP_CLASS` không đi qua endpoint generic vì capacity và tài nguyên lớp do
  module group-class sở hữu.
- Booking quota/free và xác nhận sau payment chỉ đi qua cổng hẹp
  `booking.api.BookingProvisioning` sau khi module gọi đã chốt entitlement.
- `GET /api/v1/admin/bookings/{bookingCode}`
- `GET /api/v1/admin/bookings?branchCode=...&page=1&size=20`
- `GET /api/v1/admin/bookings/calendar?branchCode=...&fromTime=...&toTime=...`
- `POST /api/v1/admin/bookings/{bookingCode}/cancel-member-request`
- `POST /api/v1/admin/bookings/{bookingCode}/cancel-by-gym`
- `POST /api/v1/admin/bookings/{bookingCode}/check-in`
- `POST /api/v1/admin/bookings/{bookingCode}/wait-customer-confirmation`
- `POST /api/v1/admin/bookings/{bookingCode}/start`
- `POST /api/v1/admin/bookings/{bookingCode}/complete`
- `POST /api/v1/admin/bookings/{bookingCode}/mark-no-show`
- `POST /api/v1/admin/bookings/{bookingCode}/interrupt`
- `POST /api/v1/admin/bookings/{bookingCode}/reassign-resource`
- `GET /api/v1/admin/booking-interruptions?branchCode=...&approvalStatus=PENDING_APPROVAL&page=1&size=20`
- `GET /api/v1/admin/booking-interruptions/{interruptionCode}`
- `POST /api/v1/admin/booking-interruptions/{interruptionCode}/approve`
- `POST /api/v1/admin/booking-interruptions/{interruptionCode}/reject`

## Rollout P11 và dữ liệu lịch sử

- Migration không tự quyết định thay người vận hành: mọi dòng
  `PENDING_APPROVAL` có từ trước vẫn ở hàng chờ sau khi deploy và phải được duyệt
  hoặc từ chối bình thường.
- Các bản cài đặt cũ có thể đã hoàn quota private room quá sớm trước khi duyệt.
  Khi duyệt, P11 nhận diện `quota_restored_at` và không hoàn lần hai; migration
  không tự thu hồi quota lịch sử vì số phút đó có thể đã được dùng tiếp. Khi từ
  chối một dòng lịch sử thuộc trường hợp này, vận hành phải đối soát thủ công.
- Backlog ngay sau P11: bổ sung endpoint ghi nhận interruption cho group class và
  massage. P11 chỉ thực thi duyệt trên interruption đã tồn tại, không mở thêm
  đường ghi sự cố cho hai vertical này.

## Race Conditions
- Hai member đặt slot lớp cuối cùng.
- Hai member đặt cùng slot PT.
- Hai member đặt cùng slot private room.
- Quota bị trừ hai lần.
- Payment callback xác nhận booking hai lần.

## Tests
- Tạo booking thành công.
- Chặn đặt trùng tài nguyên.
- Hủy trước 10 giờ có hoàn.
- Hủy trong 10 giờ không hoàn.
- No-show sau 30 phút.
- Hết hạn booking hold chưa thanh toán.

P5 chưa nối payment nên booking tạo từ endpoint generic sẽ hết hold và chuyển
`EXPIRED`. Lifecycle `CONFIRMED` được smoke test bằng SQL fixture; không có action
staff-confirm chỉ để phục vụ test.

Booking creation ghi `BookingCreated` vào transactional outbox. Các transition
`CONFIRMED`, `CANCELLED`, `NO_SHOW`, `EXPIRED`, `ABORTED` và đổi tài nguyên cũng
ghi event/outbox tương ứng; polling relay in-process được bổ sung tại P9.
