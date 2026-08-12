# Module: Massage Booking

> Bản tiếng Việt (canonical). English: [`../../en/modules/massage.md`](../../en/modules/massage.md).

## Mục đích

Quản lý danh mục dịch vụ, phòng, lịch nhân viên, quota miễn phí hằng tuần và
booking massage trả phí.

## Tác nhân

- VIP Member
- Member
- Massage Staff
- Receptionist
- CSKH
- Branch Manager
- Operation Manager
- Super Admin

## Quyền lợi và thanh toán

- VIP còn lượt miễn phí trong tuần: hệ thống trừ một lượt bằng atomic update và
  tạo booking `CONFIRMED`.
- VIP đã hết lượt: hệ thống tạo booking `PENDING_PAYMENT`, không trừ thêm lượt;
  giá lấy từ `massage_service.price` và currency lấy từ dịch vụ.
- Member không phải VIP: được đặt dịch vụ trả phí toàn phần theo BR-063, không
  được cấp và không tiêu lượt miễn phí.
- Client chỉ gửi business code và không được gửi giá. Giá và currency được
  snapshot vào `massage_booking`; thay đổi giá dịch vụ sau đó không tính lại
  booking cũ.
- Booking trả phí được gắn với một order `MASSAGE`. Thanh toán hợp lệ mới gọi
  `booking.api.BookingProvisioning.confirmAfterPayment` để chuyển sang
  `CONFIRMED`. Unique partial trên `payment_order_id` chống replay tạo liên kết
  thứ hai.
- No-show mất lượt hoặc khoản đã trả. Huỷ hợp lệ theo luật 10 giờ ghi nhận hoàn
  tiền eligibility; nếu đã dùng lượt miễn phí thì hoàn đúng một lượt bằng
  guarded update. Module massage không tự thực thi hoàn tiền.

## Chu kỳ quota tuần

- Tuần bắt đầu Thứ 2 và kết thúc Chủ nhật theo `Asia/Ho_Chi_Minh`.
- Tuần được xác định từ `booking.startTime`, không phải thời điểm request.
- Quota là snapshot của tuần. Nâng gói giữa tuần cập nhật
  `total_free_count = GREATEST(mức hiện tại, mức mới)` để quyền lợi tăng có hiệu
  lực ngay.
- Hạ gói không thu hồi lượt đã cấp trong tuần hiện tại; mức thấp hơn áp dụng từ
  tuần sau.
- Nếu có nhiều membership VIP cùng hiệu lực, lấy mức cao nhất, không cộng dồn.

## Lượt bù BR-069

Khi quản lý duyệt interruption của booking miễn phí, hệ thống không sửa counter
tuần cũ mà cấp một `massage_recovery_credit` dùng một lần. Credit hết hạn tại mốc
sớm hơn giữa 30 ngày từ lúc duyệt và ngày hết hạn membership VIP nguồn. Booking
tiếp theo claim credit bằng guarded update trước khi thử trừ quota tuần; hai
request không thể tiêu cùng một credit.

`free_quota_restored_at` là dấu claim chung cho cả huỷ hợp lệ và interruption.
Nếu đường huỷ đã phục hồi entitlement thì đường duyệt không thể cấp thêm credit.
Booking trả phí không có credit và tiếp tục qua refund P11.

## Tài nguyên và race condition

Mỗi booking tạo đồng thời hai resource slot:

- `MASSAGE_ROOM` cho phòng massage.
- `MASSAGE_STAFF` cho nhân viên thực hiện.

Exclusion constraint `booking.ex_resource_overlap` của P5 là chốt DB chống trùng
lịch. Adapter dịch lỗi riêng để chỉ rõ trùng phòng hay trùng nhân viên. Lượt miễn
phí được tiêu bằng `UPDATE ... WHERE free_used_count < total_free_count`; người
thua khi giành lượt cuối nhận `409` kèm giá phải trả nếu đặt lại và không bị âm
thầm chuyển sang booking trả phí.

## Luồng chính

### Lượt miễn phí

1. Lễ tân chọn member, chi nhánh, dịch vụ, phòng, nhân viên và giờ bắt đầu.
2. Hệ thống kiểm member, phòng, nhân viên, availability và quota tại tuần của
   `booking.startTime`.
3. Hệ thống trừ một lượt, tạo booking `CONFIRMED` cùng hai resource slot và ghi
   ledger massage trong một transaction.
4. Check-in, start, complete hoặc huỷ đều đi qua action của module massage.

5. Nếu booking đã dùng recovery credit thì credit được claim trước quota tuần;
   nếu booking này bị huỷ hợp lệ, credit chỉ được mở lại khi chưa hết hạn.

### Trả phí

1. Hệ thống tạo booking `PENDING_PAYMENT` cùng hai resource slot, không tiêu
   quota.
2. `POST /api/v1/admin/orders/massage-purchase` tạo một order `MASSAGE` với một
   item `SESSION` tham chiếu booking; `Idempotency-Key` là bắt buộc.
3. Counter payment hoặc online payment/callback kiểm amount và currency với
   snapshot server-side.
4. Khi payment thành công, order chuyển `PAID` và booking chuyển `CONFIRMED`
   trong cùng transaction. Callback lặp trả kết quả cũ, không xác nhận lại và
   không tác động quota.

## Một cửa cho thao tác ghi

Các action tạo, check-in, no-show, start, complete, huỷ và thay đổi vận hành của
massage chỉ được gọi qua API/application service của module massage. Generic
booking write từ chối type `MASSAGE`; chỉ detail, search, calendar và scheduler
nội bộ của booking được dùng chung. Quy tắc này giữ ledger quota, resource slot
và ownership nhân viên nhất quán.

`MASSAGE_STAFF` chỉ thao tác attendance cho booking của chính mình khi quyền được
cấp duy nhất từ role này. Quản lý có quyền tại chi nhánh được thao tác booking
khác mà không bị ownership check chặn nhầm.

## API chính

- `POST /api/v1/admin/massage/services`
- `POST /api/v1/admin/massage/rooms`
- `PUT /api/v1/admin/massage/staff/{employeeCode}/availability`
- `POST /api/v1/admin/massage/bookings`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/check-in`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/no-show`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/start`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/complete`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/interrupt`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/cancel-member-request`
- `POST /api/v1/admin/massage/bookings/{bookingCode}/cancel-by-gym`
- `POST /api/v1/admin/orders/massage-purchase`

Mọi endpoint nhận business code; không expose PK ra HTTP contract.

## Tests trọng yếu

- VIP còn lượt tạo booking miễn phí; VIP hết lượt và non-VIP đi đường trả phí.
- Hai request giành lượt miễn phí cuối: đúng một thắng, người thua nhận `409` có
  giá đặt lại.
- Chặn riêng trùng phòng và trùng nhân viên bằng hai resource slot.
- Huỷ hợp lệ hoàn lượt đúng một lần; no-show không hoàn lượt.
- Callback payment lặp không confirm booking lần hai, không tạo liên kết order
  thứ hai và không thay đổi lượt miễn phí.
