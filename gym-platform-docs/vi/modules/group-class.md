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
8. Khi session được hoàn tất, hệ thống chuyển theo batch các booking
   `CHECKED_IN -> COMPLETED` và ghi `booking_event` trong cùng transaction. Booking
   còn `CONFIRMED`/`WAITING_CUSTOMER_CONFIRMATION` giữ nguyên để scheduler áp
   BR-021/022, không bị ép thành no-show sớm.

### Sự cố sau khi lớp đã bắt đầu

`POST /api/v1/admin/group-classes/sessions/{sessionCode}/interrupt` ghi nhận một
sự cố BR-058 cho session đang `ONGOING`. Session chuyển sang terminal `ABORTED`
và giải phóng lịch phòng cùng instructor. Hệ thống chỉ sinh interruption
`PENDING_APPROVAL` cho booking đã `CHECKED_IN` hoặc `IN_PROGRESS`; khách chưa
check-in được gym-cancel theo BR-024 và không đi vào hàng chờ BR-058.

Một `class_session_incident` nhóm các interruption riêng của từng khách. Cùng
session chỉ tạo được một incident và cùng cặp incident-booking chỉ tạo được một
child. Quản lý duyệt hoặc từ chối cả nhóm theo kiểu all-or-nothing; duyệt child
riêng bị chặn để không tạo nhóm dở dang.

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
- `POST /api/v1/admin/group-classes/sessions/{sessionCode}/interrupt`
- `POST /api/v1/admin/group-classes/sessions/{sessionCode}/bookings`
- `GET /api/v1/admin/group-classes/sessions/{sessionCode}/bookings`
- `POST /api/v1/admin/group-classes/bookings/{bookingCode}/cancel-member-request`
- `POST /api/v1/admin/group-classes/bookings/{bookingCode}/cancel-by-gym`
- `POST /api/v1/admin/group-classes/bookings/{bookingCode}/attendance`
- `GET /api/v1/admin/members/{memberCode}/entitlements/group-class?branchCode=...`

Các action ghi generic của booking từ chối `GROUP_CLASS`; module group class gọi
cổng hẹp `booking.api` để giữ booking và sổ entitlement trong cùng transaction.
Hàng chờ duyệt nhóm dùng `/api/v1/admin/class-session-interruptions` và action
`/{incidentCode}/approve|reject`.

Endpoint entitlement dành cho nhân viên dùng `BOOKING_MANAGE` tại `branchCode`
đang thao tác. Chi nhánh chỉ scope quyền của nhân viên; class pass của member vẫn
dùng xuyên chi nhánh. API trả business code, không trả PK.

## Admin web

Admin web hiển thị lịch tuần Thứ Hai-Chủ Nhật theo `Asia/Ho_Chi_Minh`, dùng cùng
một dialog đặt lớp khi đi từ hồ sơ member hoặc từ roster session. Class pass không
khớp loại lớp vẫn được hiển thị nhưng bị vô hiệu hóa kèm lý do; nhân viên phải chọn
rõ pass hoặc lượt trial, hệ thống không tự chọn ngầm.

Filter loại lớp và trạng thái chạy ở server. Filter instructor hiện chạy trên tối
đa 100 session đã tải của tuần vì API search chưa nhận instructor; đây là giới hạn
đã biết, cần chuyển về server nếu số session mỗi tuần vượt ngưỡng này.

Sau lỗi race `409`, UI tải lại session, roster và entitlement rồi kết luận từ dữ
liệu mới; không phân loại lỗi bằng cách parse message. Dự báo hoàn lượt theo mốc
10 giờ chỉ là gợi ý, trường `entitlementRestored` từ backend mới là kết quả chính
thức.

TODO: chưa có workflow sửa một lần điểm danh nhầm. UI phải nói rõ thao tác điểm
danh không tự hoàn tác được; không dựng nút hoàn tác giả khi backend chưa có
transition và audit tương ứng.

## Ghi chú kỹ thuật

Khi xếp lớp, nếu phòng đã khai `capacity` thì sức chứa lớp không được vượt quá
con số đó. Nếu `branch_room.capacity` là `NULL`, hệ thống không suy diễn hoặc áp
dụng sức chứa mặc định. Kiểm tra này bảo đảm dữ liệu lớp nhất quán với dữ liệu
phòng đã khai và được thực hiện tại service, không phải bằng constraint chéo
schema.

TODO (module branch): nếu capacity phòng bị giảm xuống dưới sức chứa của các lớp
đã xếp, các lớp cũ hiện không tự động trở thành không hợp lệ.

Migration tạo `ABORTED` phải drop và dựng lại hai GiST exclusion constraint.
Thao tác này lấy khóa `ACCESS EXCLUSIVE`; khi bảng lớn phải lên lịch triển khai vì
ghi class session bị chặn trong lúc PostgreSQL dựng lại index.

Các session đã `COMPLETED` trước khi có cascade có thể còn booking kẹt ở
`CHECKED_IN`. Vận hành gọi lại action `complete` cho session đó; action replay chỉ
chuyển các booking `CHECKED_IN` còn tồn đọng, không phát lại event hoàn tất session
và không đụng booking `CONFIRMED`/`WAITING_CUSTOMER_CONFIRMATION`.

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
