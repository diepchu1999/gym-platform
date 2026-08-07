# Module: Private Room

> Bản tiếng Việt (canonical). English: [`../../en/modules/private-room.md`](../../en/modules/private-room.md).

## Mục đích
Quản lý phòng gym riêng và booking theo giờ.

## Tác nhân
- VIP Member
- Member
- Receptionist
- CSKH
- Operation Manager
- Branch Manager
- Cleaner
- Super Admin

## Quy tắc nghiệp vụ
- Private room phải đặt trước khi dùng.
- VIP có quota giờ private room theo tháng.
- Mỗi booking tối đa 2 giờ.
- Nếu quota VIP không đủ, hệ thống dùng hết quota còn lại và tính phí phần vượt.
- Member không phải VIP được thuê phòng bằng cách trả toàn bộ phí theo giờ; không được cấp và không tiêu quota.
- Chỉ `MAINTENANCE` và `CLOSED` chặn booking tương lai. Trùng lịch do booking engine kiểm soát.

### Ghi chú quota tháng
- Tháng quota lấy theo `booking.start_time` trong múi giờ `Asia/Ho_Chi_Minh`.
- Quota là snapshot: nâng gói trong tháng nâng `total_minutes` bằng mức lớn hơn; hạ gói không thu hồi quota đã cấp và áp dụng từ tháng kế tiếp.
- Nếu có nhiều membership VIP cùng hiệu lực, dùng quyền lợi cao nhất, không cộng dồn.
- `used_minutes` là số phút đã chốt; `reserved_minutes` là số phút đang giữ cho booking `PENDING_PAYMENT`. Constraint DB `used_minutes + reserved_minutes <= total_minutes` là chốt có thẩm quyền chống cấp vượt quota.
- Booking thuần quota tăng thẳng `used_minutes`. Booking vừa dùng quota vừa trả tiền tăng `reserved_minutes` và tạo một dòng reservation có cùng hạn với payment hold.
- Thanh toán hợp lệ chuyển reservation `HELD -> CONSUMED` đồng thời chuyển phút từ `reserved_minutes` sang `used_minutes`. Hold hết hạn hoặc booking chờ tiền bị huỷ chuyển `HELD -> RELEASED` đồng thời giảm `reserved_minutes`.
- Lazy cleanup chạy trước mỗi lần cấp quota; scheduler chỉ là lớp phụ trợ. Mỗi thao tác sửa reservation ledger và bộ đếm quota trong cùng transaction, bằng guarded SQL để callback và cleanup không thể cùng thắng.

### Ghi chú giá
- Giá tính theo phút thực tế: `paidMinutes = durationMinutes - quotaMinutes`, `paidAmount = hourlyPrice * paidMinutes / 60`.
- Không làm tròn thời gian lên block. Tiền chỉ làm tròn một lần ở kết quả cuối theo đơn vị nhỏ nhất của currency (`VND`: scale 0, `HALF_UP`).
- `quotaMinutes`, `paidMinutes`, `paidAmount`, `hourlyPriceSnapshot` và `currency` được snapshot vào booking. Thay đổi giá phòng sau đó không tính lại booking cũ.
- Currency của phòng phải khớp currency của order khi nối thanh toán ở P6.C3; không cộng hoặc so sánh tiền khác currency.

### Đối soát quota reservation
Chạy truy vấn đối soát sau sự cố callback/cleanup, khi số dư quota hiển thị bất
thường, và luôn chạy trước mọi thao tác sửa dữ liệu thủ công. Truy vấn chỉ đọc tại
`gym-platform-api/src/main/resources/sql/privateroom/reconcile_quota_reservations.sql`.
Kết quả bình thường không có dòng nào. `difference != 0` nghĩa là
`private_room_quota.reserved_minutes` khác tổng reservation đang `HELD` và cần
điều tra trước khi sửa dữ liệu. Truy vấn cũng trả
`unexpired_reservation_minutes` để phân biệt reservation còn thời gian với
reservation đã quá hạn nhưng cleanup chưa claim; bộ đếm chỉ giảm khi cleanup
guarded thực sự chuyển ledger sang `RELEASED`.

### Nối thanh toán P6.C3
- Dùng `OrderType.PRIVATE_ROOM`, không dùng `BOOKING_EXTRA`: khoản tiền này xác nhận
  booking private room ban đầu; `BOOKING_EXTRA` dành cho phụ phí phát sinh sau khi
  booking đã được thiết lập.
- Luồng có hai bước. `POST /private-rooms/bookings` tạo booking và snapshot giá;
  `POST /orders/private-room-purchase` tạo order không contract từ snapshot đó.
  Client không gửi amount, currency hay số phút phải trả.
- Order có đúng một item `SESSION` trỏ logical tới `booking.id`. Cột
  `private_room_booking.payment_order_id` và unique index bảo đảm một booking chỉ
  được một order sở hữu, kể cả hai idempotency key chạy đồng thời.
- Trước khi nhận thanh toán, payment kiểm lại member, branch, order ownership,
  amount, currency và payment hold còn hiệu lực qua `privateroom.api`.
- Trong cùng transaction thanh toán hợp lệ: order chuyển `PAID`, reservation
  `HELD -> CONSUMED` và quota `reserved -> used`, rồi booking mới chuyển
  `PENDING_PAYMENT -> CONFIRMED`. Callback replay trả kết quả cũ và không chuyển
  quota hay xác nhận booking lần hai.
- Booking thuần quota không tạo order. Booking chờ tiền hết hạn được booking
  scheduler chuyển `EXPIRED`; private-room cleanup nhả reservation theo cùng
  `expires_at`, không tạo phụ thuộc ngược từ booking sang private room.

### Ghi chú trạng thái phòng
- `AVAILABLE`, `IN_USE` và `CLEANING` phản ánh trạng thái vận hành hiện tại; chúng không thay thế lịch booking.
- `BOOKED` được giữ để tương thích schema nhưng cố ý không dùng. Lịch và chống trùng nằm trong `booking.booking` và `booking.booking_resource_slot`; đặt `BOOKED` trên phòng sẽ chặn sai các booking tương lai.
- Check-in chuyển `AVAILABLE -> IN_USE`; hoàn tất hoặc dừng giữa buổi chuyển `IN_USE -> CLEANING`; Cleaner dùng action riêng để chuyển `CLEANING -> AVAILABLE`.
- Manager điều khiển `MAINTENANCE` và `CLOSED`. Epic này không mô hình hoá lịch bảo trì theo khoảng thời gian nên hai trạng thái này chặn fail-closed.

## Luồng chính
1. Member chọn chi nhánh, phòng riêng, ngày và giờ.
2. Hệ thống kiểm tra thời lượng tối đa 2 giờ.
3. Hệ thống kiểm tra phòng còn trống.
4. Hệ thống kiểm tra quota VIP.
5. Nếu quota đủ toàn bộ thời lượng, booking thành `CONFIRMED` và quota chuyển thẳng vào `used_minutes`.
6. Nếu cần trả phí, booking thành `PENDING_PAYMENT`; phần quota được giữ trong `reserved_minutes` tới đúng hạn payment hold.
7. Member đến và check-in.
8. Phòng chuyển IN_USE.
9. Booking hoàn thành và phòng chuyển CLEANING/AVAILABLE.

## Trường dữ liệu gợi ý

Private Room:
- id, code, branch_id, room_id, name, capacity, status, hourly_price, currency

Private Room Quota:
- id, member_id, year_month, total_minutes, used_minutes, reserved_minutes

Private Room Quota Reservation:
- id, booking_id, quota_id, reserved_minutes, expires_at, status, consumed_at, released_at

Private Room Booking Detail:
- booking_id, private_room_id, member_id, private_room_quota_id, duration_minutes, quota_minutes, paid_minutes, paid_extra_amount, hourly_price_snapshot, currency, payment_hold_expires_at, payment_order_id, quota_restored_at

## Gợi ý API
- `POST /api/v1/admin/private-rooms`
- `PUT /api/v1/admin/private-rooms/{privateRoomCode}`
- `GET /api/v1/admin/private-rooms`
- `GET /api/v1/admin/private-rooms/{privateRoomCode}`
- `GET /api/v1/admin/private-rooms/{privateRoomCode}/calendar`
- `POST /api/v1/admin/private-rooms/{privateRoomCode}/maintenance`
- `POST /api/v1/admin/private-rooms/{privateRoomCode}/close`
- `POST /api/v1/admin/private-rooms/{privateRoomCode}/reopen`
- `POST /api/v1/admin/private-rooms/{privateRoomCode}/cleaning-complete`
- `POST /api/v1/admin/private-rooms/bookings`
- `POST /api/v1/admin/orders/private-room-purchase`
- `POST /api/v1/admin/orders/{orderCode}/payments/counter`
- `POST /api/v1/admin/orders/{orderCode}/payments/online`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/cancel-member-request`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/cancel-by-gym`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/check-in`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/no-show`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/start`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/complete`
- `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/interrupt`

## Edge cases
- Thời lượng booking lớn hơn 2 giờ.
- Quota VIP không đủ.
- Phòng chuyển bảo trì sau khi đặt; booking đã có cần xử lý vận hành riêng.
- Khách trễ; CSKH giữ 30 phút.
- No-show.

## Tests
- VIP đặt bằng quota.
- Từ chối đặt quá 2 giờ.
- Chặn phòng double-book.
- Trừ quota atomic.
- Hai booking cùng nhắm vào quota còn lại được serialize ở quota row; booking sau phải báo giá theo phần quota thực sự còn lại.
- Callback thanh toán và cleanup reservation không thể cùng claim một reservation.
- Hủy trước 10 giờ khôi phục quota.
