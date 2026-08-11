# Module: PT Booking

> Bản tiếng Việt (canonical). English: [`../../en/modules/pt-booking.md`](../../en/modules/pt-booking.md).

## Mục đích
Quản lý booking huấn luyện viên cá nhân 1 kèm 1.

## Tác nhân
- Member
- PT
- Receptionist
- CSKH
- Branch Manager
- Operation Manager
- Super Admin

## Quy tắc nghiệp vụ
- PT là 1 kèm 1.
- P6.B đọc bảo thủ BR-031: mỗi buổi cố định 90 phút và client không được gửi
  thời lượng. Đây là policy ở application, không siết DB thành `= 90` để tránh
  biến chính sách thương mại dễ đổi thành migration bắt buộc.
- Dịch vụ PT hoạt động 06:00–22:00.
- Gym hoạt động 24/24, nhưng PT không đặt được ngoài 06:00–22:00.
- Khách trả phí theo buổi PT, online hoặc tại quầy.
- PT không được trùng lịch booking.
- Member không được trùng lịch booking.
- Đánh giá PT ẩn danh với PT nhưng quản lý thấy được.
- Gói PT bán theo hạng. Pass chỉ đặt được PT thuộc hạng snapshot của pass, trừ
  quyền tiếp tục với chính PT đã nâng hạng theo BR-060.

## Hồ sơ và lịch làm việc PT

- Trainer profile được expose bằng business code `PTR-xxxxxx`; không lộ PK.
- Hạng PT là catalog runtime `trainer_tier` với business code `PTT-xxxxxx`.
  `trainer_profile.trainer_tier_id` là bắt buộc; cột text tự do `level` đã bị
  xoá để tránh hai nguồn sự thật. `PT_TIER_MANAGE` chỉ dành cho Super Admin và
  Operation Manager; Branch Manager chỉ gán một hạng đang active khi quản lý
  profile qua `PT_PROFILE_MANAGE`.
- `package_plan_tier` là logical mapping do module PT sở hữu từ một
  `package_plan` loại `PT_SESSION` sang đúng một hạng. Không thêm kiến thức hạng
  PT vào schema `membership`.
- Một staff chỉ có một trainer profile trong P6.B. Tạo profile và kích hoạt lại
  profile yêu cầu staff đang active và có assignment `PERSONAL_TRAINER` tại đúng
  chi nhánh của profile.
- Quản lý thay thế toàn bộ availability của một PT trong một transaction. Hệ
  thống khóa trainer profile trước khi delete/insert để hai request đồng thời
  không trộn thành một lịch lai.
- PT đọc và sửa availability của chính mình qua `PT_MANAGE_OWN`. Ownership được
  kiểm trong service bằng staff resolve từ JWT so với `trainer_profile.staff_id`.
- `day_of_week` dùng `0=Sunday`, `1=Monday`, ..., `6=Saturday`.

`trainer_availability.start_time/end_time` là PostgreSQL `TIME`, không chứa múi
giờ. Mọi giá trị phải được diễn giải là giờ địa phương `Asia/Ho_Chi_Minh`, không
phải UTC. Constraint `ck_pt_hours` của V015 chỉ cho lưu availability trong
`06:00–22:00`. Khi đặt buổi, application còn phải bắt buổi PT nằm trọn trong một
availability window; nhờ đó BR-032 có nền bảo vệ bắc cầu từ DB, còn kiểm tra tại
application là lớp phòng thủ và thông báo lỗi nghiệp vụ rõ hơn.

`trainer_profile.price_per_session` hiện chỉ là dữ liệu tham khảo và không phải
nguồn tiền. Dòng tiền PT chỉ lấy từ `package_plan.price`.

TODO: khi có chính sách giá PT chi tiết hơn, rà lại hoặc bỏ
`trainer_profile.price_per_session`; không được dùng trường tham khảo này làm
nguồn tiền song song với `package_plan.price`.

## Luồng bán gói PT theo hạng

1. Staff tạo order qua `POST /api/v1/admin/orders/pt-session-purchase` với
   `order_type=PT_SESSION`, đúng một item `SESSION`, `quantity=1`, không contract.
2. Plan phải active, có `packageType=PT_SESSION`, `totalSessions > 0`, thời hạn
   hợp lệ và đã map sang một hạng trong `pt.package_plan_tier`. Thiếu mapping bị
   chặn trước khi ghi order.
3. Giá và currency lấy duy nhất từ `package_plan`; client không được gửi giá.
4. Counter payment hoặc online callback hợp lệ kiểm lại cấu trúc order, plan và
   mapping trước khi chuyển order sang `PAID`.
5. Payment gọi cổng hẹp `pt.api.PtSessionPassProvisioning`. Module PT tự đọc
   mapping và tạo `pt_session_pass` với snapshot hạng tại thời điểm activation.
6. `ux_pt_session_pass_source_order_once` bảo đảm một order chỉ sinh một pass.
   Callback/replay hợp lệ trả lại pass đã tạo, không sinh pass thứ hai.

## Pass và booking theo hạng

- `pt_session_pass.trainer_tier_scope_id` luôn khác NULL và là snapshot hạng tại
  thời điểm bán. Đổi mapping plan hoặc nâng hạng PT không viết lại pass cũ.
- Đặt buổi consume pass bằng một câu `UPDATE` atomic: pass phải thuộc member,
  `ACTIVE`, còn lượt, còn hiệu lực, và cùng hạng với PT hoặc đã có ít nhất một
  `pt_booking.completed_by_trainer_at IS NOT NULL` của chính pass/PT đó.
- Booking đã tạo lưu snapshot `pt_booking.trainer_tier_id`. Booking bị huỷ,
  `NO_SHOW` hoặc `ABORTED` không có `completed_by_trainer_at` nên không thể tạo
  quyền BR-060.
- Mỗi buổi dùng `booking_resource_slot(resource_type='TRAINER')`; constraint
  `ex_resource_overlap` của booking engine là chốt race chống hai member đặt
  cùng PT cùng giờ. Module PT không xây cơ chế overlap thứ hai.
- Huỷ đủ điều kiện theo luật 10 giờ hoặc gym-cancel claim
  `entitlement_restored_at` rồi hoàn đúng một lượt bằng atomic update. Pass
  `USED_UP` chỉ về `ACTIVE` nếu còn hiệu lực; hết hạn thì thành `EXPIRED`.
- Tất cả action ghi của booking loại `PT` bị chặn ở endpoint booking generic.
  Tạo, huỷ, check-in, no-show, start, complete, interrupt và đổi PT phải đi qua
  endpoint PT để ownership, pass, snapshot và restoration không lệch nhau.

## Luồng chính
1. Member chọn PT, chi nhánh, ngày và slot 90 phút.
2. Hệ thống kiểm tra PT rảnh và giờ dịch vụ.
3. Hệ thống atomic consume một lượt từ pass phù hợp hạng.
4. Hệ thống tạo booking `CONFIRMED` và giữ resource slot `TRAINER` trong cùng
   transaction. Pass đã được bán qua chuỗi order/payment P6.B3 trước bước này.
5. Member đến và check-in.
6. PT bắt đầu và hoàn thành buổi; lúc hoàn thành mới set
   `completed_by_trainer_at`.
7. Member đánh giá PT (P8, ngoài phạm vi P6.B).

## Trường dữ liệu gợi ý

Trainer:
- id, staff_id, branch_id, trainer_tier_id, specialties, price_per_session, status

Trainer Tier:
- id, code, name, description, status, sort_order

Package Plan Tier:
- package_plan_id, trainer_tier_id

PT Session Pass:
- id, code, member_id, trainer_tier_scope_id, total_sessions,
  remaining_sessions, valid_from, valid_to, status, source_order_id

Trainer Availability:
- id, trainer_id, day_of_week, start_time, end_time, branch_id

PT Booking Detail:
- booking_id, trainer_id, pt_session_pass_id, trainer_tier_id,
  duration_minutes, price, completed_by_trainer_at, entitlement_restored_at

PT Rating:
- Dữ liệu nằm duy nhất ở `rating.rating`, không còn bảng `pt.pt_rating`.
- `booking_id`, `subject_id` là trainer, `author_member_id`, `branch_id`, rating,
  comment, `author_visible_to_subject=false`, created_at.
- Chỉ booking đã hoàn thành, đúng member và đúng trainer mới đủ điều kiện rating.
- PT được xem điểm/nội dung của chính mình nhưng không thấy tác giả theo BR-035;
  manager dùng endpoint riêng có `RATING_VIEW_AUTHOR` và lần đọc danh tính được audit.
- Chưa có HTTP submit rating cho staff. Đường submit chờ member authentication để
  chính member phát biểu ý kiến của mình, không cho nhân viên nhập hộ.

## API hiện tại (P6.B1–B3)
- `POST|PUT|GET /api/v1/admin/pt/tiers...`
- `PUT|GET /api/v1/admin/pt/package-plans/{packagePlanCode}/tier`
- `POST /api/v1/admin/pt/trainers`
- `PUT /api/v1/admin/pt/trainers/{trainerCode}`
- `GET /api/v1/admin/pt/trainers/{trainerCode}`
- `GET /api/v1/admin/pt/trainers?branchCode=...&page=1&size=20`
- `GET|PUT /api/v1/admin/pt/trainers/{trainerCode}/availability`
- `GET /api/v1/admin/pt/me`
- `GET|PUT /api/v1/admin/pt/me/availability`
- `POST /api/v1/admin/pt/bookings`
- `POST /api/v1/admin/pt/bookings/{bookingCode}/check-in|no-show|start|complete`
- `POST /api/v1/admin/pt/bookings/{bookingCode}/cancel-member-request|cancel-by-gym`
- `POST /api/v1/admin/pt/bookings/{bookingCode}/interrupt|reassign-trainer`
- `POST /api/v1/admin/pt/me/bookings/{bookingCode}/start|complete`
- `POST /api/v1/admin/orders/pt-session-purchase`
- `POST /api/v1/admin/orders/{orderCode}/payments/counter`
- `POST /api/v1/admin/orders/{orderCode}/payments/online`
- `POST /api/v1/payments/callback/{provider}`

Permission:
- `PT_VIEW`: đọc profile/availability tại chi nhánh.
- `PT_PROFILE_MANAGE`: tạo và sửa profile.
- `PT_SCHEDULE_MANAGE`: sửa availability của bất kỳ PT nào tại chi nhánh.
- `PT_MANAGE_OWN`: PT chỉ đọc/sửa dữ liệu của chính mình.
- `PT_TIER_MANAGE`: quản lý catalog hạng và mapping plan toàn hệ thống.

Search profile dùng `count(*) OVER()` và resolve branch/staff theo batch qua API,
không query chéo schema và không tạo N+1.

## Edge cases
- Đặt ngoài 06:00–22:00.
- PT bận hoặc nghỉ.
- Chưa thanh toán trước khi hold hết hạn.
- Khách trễ; CSKH giữ 30 phút.
- Khách no-show.
- PT hủy do sự cố khẩn cấp.
- Buổi bị dừng giữa chừng và chuyển `ABORTED` theo BR-057..059 không có
  `completed_by_trainer_at`, vì vậy không được tính là buổi hoàn thành và không
  tạo quyền tiếp tục dùng pass hạng cũ theo BR-060. Đây là lựa chọn có chủ đích
  của chủ dự án; nếu chính sách thay đổi thì điều kiện grandfather trong câu SQL
  consume pass là điểm cần sửa.

## Tests
- Đặt PT thành công.
- Từ chối slot ngoài giờ hoạt động.
- Chặn PT double-book.
- Chặn member trùng booking.
- Đánh giá ẩn danh với PT.
- Hai request cùng consume pass còn một lượt: đúng một request thắng.
- Pass hạng cũ chỉ grandfather khi chính pass/PT có buổi hoàn thành.
- Callback thanh toán lặp không sinh pass PT thứ hai cho cùng source order.
