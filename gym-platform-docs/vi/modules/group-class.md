# Module: Group Class

> Bản tiếng Việt (canonical). English: [`../../en/modules/group-class.md`](../../en/modules/group-class.md).

## Mục đích
Quản lý gói group class bổ sung, buổi học, booking, điểm danh và sức chứa.

## Tác nhân
- Member
- Instructor
- Receptionist
- CSKH
- Branch Manager
- Operation Manager
- Sales
- Super Admin

## Quy tắc nghiệp vụ
- Group class là add-on bán theo số buổi.
- Class pass được bán bằng order `CLASS_PASS` với đúng một item `SESSION`,
  `quantity=1`; class pass không cần contract.
- Chỉ payment hợp lệ chuyển order sang `PAID` mới được tạo class pass. Không tạo
  membership và không thay đổi trạng thái member trong luồng này.
- Trial gồm 1 buổi group class miễn phí.
- Member cần class pass đang hiệu lực hoặc quyền lợi trial mới được đặt.
- Lớp có loại, huấn luyện viên, phòng, lịch và sức chứa.
- Không cho đặt khi lớp đầy.
- Không cho trùng lịch phòng/huấn luyện viên.
- No-show mất buổi.
- Hủy hợp lệ hoàn lại buổi.

## Luồng chính
1. Sales/receptionist tạo order `CLASS_PASS` từ package plan có
   `total_sessions` và `duration_days` hợp lệ.
2. Payment hợp lệ chuyển order sang `PAID` và gọi cổng hẹp
   `groupclass.api.ClassPassProvisioning` để tạo pass `ACTIVE`.
3. Member chọn buổi học hoặc dùng quyền lợi trial.
4. Hệ thống kiểm tra pass/quyền lợi và sức chứa.
5. Trong cùng một transaction, hệ thống trừ pass hoặc chiếm quyền lợi trial,
   tăng `booked_count`, tạo booking `CONFIRMED` và ghi `class_booking`.
6. Member đến và check-in.
7. Instructor/receptionist xác nhận điểm danh.
8. Booking hoàn thành.

`source_order_id` có unique index nên cùng một order chỉ tạo tối đa một class
pass, kể cả provider gửi callback thanh toán lặp lại.

Huỷ booking phải đi qua endpoint của module group class. Một lần huỷ hợp lệ theo
BR-019/020 hoặc do gym huỷ theo BR-024 sẽ hoàn entitlement đúng một lần và giảm
`booked_count` trong cùng transaction. No-show không hoàn entitlement.

## Nguồn sự thật của điểm danh

`booking.status` là nguồn sự thật duy nhất; `class_booking` không lưu một trạng
thái điểm danh thứ hai. Khi đọc roster, hệ thống lấy booking theo batch và ánh xạ:

- `CONFIRMED`, `WAITING_CUSTOMER_CONFIRMATION` -> `BOOKED`.
- `CHECKED_IN`, `IN_PROGRESS`, `COMPLETED`, `ABORTED` -> `ATTENDED`.
- `NO_SHOW` -> `NO_SHOW`.
- `CANCELLED`, `EXPIRED`, `REFUNDED` -> `CANCELLED`.

`ABORTED` được hiển thị là `ATTENDED` vì member đã đến và buổi tập đã bắt đầu
trước khi bị gián đoạn; đây không phải là trạng thái hoàn thành dịch vụ.

## Trường dữ liệu gợi ý

Class Type:
- id, code, name, description

Class Session:
- id, class_type_id, branch_id, room_id, instructor_id, start_time, end_time, capacity, booked_count, status

Class Pass:
- id, member_id, class_type_scope, total_sessions, remaining_sessions, valid_from, valid_to, status, source_order_id

Class Booking Detail:
- booking_id, class_session_id, class_pass_id, entitlement_restored_at

## API hiện tại
- `POST /api/v1/admin/orders/class-pass-purchase`
- `GET|POST /api/v1/admin/group-classes/types`
- `GET /api/v1/admin/group-classes/types/{typeCode}`
- `GET|POST /api/v1/admin/group-classes/sessions`
- `GET /api/v1/admin/group-classes/sessions/{sessionCode}`
- `POST /api/v1/admin/group-classes/sessions/{sessionCode}/open|start|complete|cancel`
- `POST /api/v1/admin/group-classes/sessions/{sessionCode}/bookings`
- `GET /api/v1/admin/group-classes/sessions/{sessionCode}/bookings`
- `POST /api/v1/admin/group-classes/bookings/{bookingCode}/cancel-member-request`
- `POST /api/v1/admin/group-classes/bookings/{bookingCode}/cancel-by-gym`
- `POST /api/v1/admin/group-classes/bookings/{bookingCode}/attendance`

Các action ghi generic của booking từ chối `GROUP_CLASS`; module group class gọi
cổng hẹp `booking.api` để giữ booking và sổ entitlement trong cùng transaction.

## Ghi chú kỹ thuật

Khi xếp lớp, nếu phòng đã khai `capacity` thì sức chứa lớp không được vượt quá
con số đó. Nếu `branch_room.capacity` là `NULL`, hệ thống không suy diễn hoặc áp
dụng sức chứa mặc định. Kiểm tra này bảo đảm dữ liệu lớp nhất quán với dữ liệu
phòng đã khai và được thực hiện tại service, không phải bằng constraint chéo
schema.

TODO (module branch): nếu capacity phòng bị giảm xuống dưới sức chứa của các lớp
đã xếp, các lớp cũ hiện không tự động trở thành không hợp lệ.

## Race Conditions
- Slot cuối bị hai member đặt.
- Cùng buổi class pass bị trừ hai lần.
- Cùng member chiếm quyền lợi trial ở hai request đồng thời.
- Cùng member đặt hai lần một class session.
- Instructor bị double-book.
- Phòng bị double-book.

## Tests
- Đặt lớp bằng class pass.
- Đặt lớp bằng quyền lợi trial.
- Từ chối đặt khi không có pass.
- Từ chối lớp đầy.
- Hủy trước 10 giờ hoàn lại buổi.
- No-show tiêu thụ buổi.
