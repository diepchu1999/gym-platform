# Danh mục luồng trạng thái (Status Flow Catalog)

> Bản tiếng Việt (canonical). English: [`../../en/business/status-flow.md`](../../en/business/status-flow.md).
> Lưu ý: tên trạng thái (enum) giữ nguyên tiếng Anh vì khớp với code.

## Trạng thái Member

```text
LEAD -> REGISTERED -> KYC_PENDING -> ACTIVE
ACTIVE -> INACTIVE
ACTIVE -> SUSPENDED
ACTIVE -> BLACKLISTED
INACTIVE -> ACTIVE
SUSPENDED -> ACTIVE
```

Ý nghĩa:
- LEAD: khách tiềm năng, chưa đăng ký thành member đầy đủ.
- REGISTERED: đã tạo tài khoản/hồ sơ.
- KYC_PENDING: đang chờ xác minh CCCD/sinh viên.
- ACTIVE: member hợp lệ.
- INACTIVE: không có gói đang hoạt động hoặc không hoạt động lâu.
- SUSPENDED: tạm khóa bởi quy tắc hệ thống/admin.
- BLACKLISTED: bị khóa do vấn đề nghiêm trọng.

Luồng tự động nội bộ:
- KYC được duyệt hoặc membership chuyển `PENDING_PAYMENT -> ACTIVE` có thể nâng
  member từ `REGISTERED`/`KYC_PENDING` lên `ACTIVE`.
- Luồng tự động không được mở lại member đang `INACTIVE`, `SUSPENDED` hoặc
  `BLACKLISTED`.
- `INACTIVE`/`SUSPENDED -> ACTIVE` chỉ đi qua action khôi phục có
  `MEMBER_STATUS_RESTORE`, lý do bắt buộc và audit. `BLACKLISTED` vẫn là ngõ cụt
  trong hệ thống. Khôi phục member không thay đổi membership hoặc hợp đồng.

## Trạng thái KYC / Verification

```text
NOT_SUBMITTED -> PENDING -> APPROVED
PENDING -> REJECTED
PENDING -> REQUEST_RESUBMIT
APPROVED -> EXPIRED
```

## Trạng thái Trial

```text
CREATE_AFTER_KYC_APPROVED -> ACTIVE -> EXPIRED
ACTIVE -> CONVERTED
```

Luồng hiện tại chỉ tạo `trial_usage` sau khi KYC đã `APPROVED`, vì vậy record được
insert trực tiếp ở `ACTIVE`; không tạo một trạng thái `KYC_PENDING` trung gian rồi
chuyển ngay trong cùng request. `KYC_PENDING`/`CANCELLED` được giữ trong catalog DB
cho luồng giữ suất trước KYC nếu được chốt và triển khai về sau.

TODO: cần lifecycle job đưa `trial_usage` và membership trial sang `EXPIRED` sau
`trial_ended_at`; scheduler nằm ngoài epic Member KYC + Trial hiện tại.

## Trạng thái Membership

```text
PENDING_PAYMENT -> ACTIVE -> EXPIRED
ACTIVE -> SUSPENDED
ACTIVE -> CANCELLED
```

`PENDING_PAYMENT -> ACTIVE` là transition nội bộ dành cho provisioning sau trial
hoặc payment hợp lệ. API admin không được phép thực hiện transition này.

## Trạng thái Contract

```text
DRAFT -> PENDING_SIGNATURE -> ACTIVE -> EXPIRED
DRAFT -> CANCELLED
PENDING_SIGNATURE -> CANCELLED
ACTIVE -> TERMINATED
ACTIVE -> SUSPENDED
SUSPENDED -> ACTIVE
```

## Trạng thái Payment

```text
UNPAID -> PENDING_PAYMENT -> PAID
PENDING_PAYMENT -> FAILED
PENDING_PAYMENT -> EXPIRED
PAID -> REFUNDED
PAID -> PARTIALLY_REFUNDED
```

## Trạng thái Installment Application

```text
DRAFT -> SUBMITTED -> PENDING_PROVIDER_APPROVAL -> APPROVED -> DISBURSED
PENDING_PROVIDER_APPROVAL -> REJECTED
DRAFT -> CANCELLED
SUBMITTED -> CANCELLED
```

`APPROVED` chưa phải thanh toán hợp lệ. Chỉ action guarded
`APPROVED -> DISBURSED` mới tạo payment `INSTALLMENT` ở `PAID` và kích hoạt
contract/membership; đây là điểm kích hoạt duy nhất của luồng trả góp.

## Trạng thái Booking

```text
DRAFT -> PENDING_PAYMENT -> CONFIRMED -> CHECKED_IN -> IN_PROGRESS -> COMPLETED
CONFIRMED -> WAITING_CUSTOMER_CONFIRMATION -> CHECKED_IN
CHECKED_IN -> ABORTED
IN_PROGRESS -> ABORTED
WAITING_CUSTOMER_CONFIRMATION -> NO_SHOW
PENDING_PAYMENT -> EXPIRED
PENDING_PAYMENT -> CANCELLED
CONFIRMED -> CANCELLED
WAITING_CUSTOMER_CONFIRMATION -> CANCELLED
CONFIRMED -> NO_SHOW
NO_SHOW -> terminal
EXPIRED -> terminal
ABORTED -> terminal
CANCELLED -> REFUNDED
```

Ghi chú:
- Booking miễn phí/dùng quota có thể bỏ qua PENDING_PAYMENT và vào thẳng CONFIRMED.
- Booking trả phí nên bắt đầu ở PENDING_PAYMENT và hết hạn nếu không thanh toán trong thời gian giữ chỗ.
- `WAITING_CUSTOMER_CONFIRMATION` là tùy chọn; scheduler được phép chuyển
  `CONFIRMED` thẳng sang `NO_SHOW` tại `start_time + 30 phút`.
- Riêng group class, action hoàn tất session chuyển theo batch booking
  `CHECKED_IN -> COMPLETED` trong cùng transaction. Booking chưa check-in giữ
  nguyên để scheduler no-show áp đúng mốc 30 phút của BR-021/022.
- Không cho huỷ sau `CHECKED_IN`. `REFUNDED` được giữ cho projection trạng thái
  booking sau hoàn tiền về sau; P11 giữ booking sự cố ở `ABORTED` và theo dõi
  phục hồi qua approval status cùng refund riêng.
- `ABORTED` là buổi đã bắt đầu nhưng phải dừng giữa chừng theo BR-056…059. Khi
  vào trạng thái này, các resource slot còn hoạt động được nhả trong cùng
  transaction. Đổi tài nguyên thành công không đổi trạng thái booking.

## Trạng thái duyệt phục hồi và hoàn tiền thủ công

```text
PENDING_APPROVAL -> APPROVED
PENDING_APPROVAL -> REJECTED

APPROVED + có tiền cần hoàn -> refund PENDING -> COMPLETED
```

- `REJECTED` là terminal: không phục hồi tiền, buổi hoặc quota.
- Khi `APPROVED`, quyền lợi được phục hồi theo snapshot eligibility đã lưu; không
  tính lại policy theo trạng thái hiện tại.
- Refund `PENDING` nghĩa là đã được duyệt nhưng kế toán chưa ghi nhận chi tiền
  ngoài hệ thống. Người hoàn tất phải khác người duyệt và phải ghi chú.
- `FAILED` vẫn được giữ trong schema refund cho luồng xử lý thất bại sau này;
  P11 chưa có action chuyển vào trạng thái này.

## Trạng thái Class Session

```text
SCHEDULED -> OPEN_FOR_BOOKING
OPEN_FOR_BOOKING -> FULL
FULL -> OPEN_FOR_BOOKING
OPEN_FOR_BOOKING -> ONGOING -> COMPLETED
FULL -> ONGOING -> COMPLETED
ONGOING -> ABORTED
SCHEDULED -> CANCELLED
OPEN_FOR_BOOKING -> CANCELLED
FULL -> CANCELLED
```

`FULL -> OPEN_FOR_BOOKING` xảy ra khi một booking được huỷ và slot được hoàn
trước khi lớp bắt đầu.
`ABORTED` là terminal và chỉ dùng khi một incident BR-058 kết thúc lớp đã bắt
đầu. Các booking đã check-in chuyển `ABORTED`; khách chưa check-in được
gym-cancel theo BR-024. Duyệt hoặc từ chối incident áp dụng nguyên tử cho toàn
bộ child interruption.

Massage recovery credit có flow:

```text
AVAILABLE -> CONSUMED
AVAILABLE -> EXPIRED (sau 30 ngày hoặc khi membership VIP nguồn hết hạn)
CONSUMED -> AVAILABLE (huỷ hợp lệ khi credit vẫn còn hiệu lực)
```

Credit được claim trước quota massage tuần. `free_quota_restored_at` bảo đảm
cùng booking không vừa được hoàn do huỷ vừa sinh thêm credit do interruption.

## Trạng thái Class Pass

```text
payment hợp lệ -> ACTIVE
ACTIVE -> USED_UP
USED_UP -> ACTIVE
USED_UP -> EXPIRED
```

Class pass được tạo `ACTIVE` chỉ sau khi order `CLASS_PASS` đã `PAID`.
`USED_UP -> ACTIVE` chỉ xảy ra khi một lượt đủ điều kiện được hoàn trong thời
hạn pass; nếu pass đã hết hạn tại thời điểm hoàn thì chuyển sang `EXPIRED`.

## Trạng thái PT Session Pass

```text
payment hợp lệ -> ACTIVE
ACTIVE -> USED_UP
USED_UP -> ACTIVE
USED_UP -> EXPIRED
ACTIVE -> CANCELLED
```

P6.B2 consume một lượt trước khi tạo booking PT `CONFIRMED`. `USED_UP -> ACTIVE`
chỉ xảy ra khi booking được huỷ đủ điều kiện hoàn lượt và pass còn hiệu lực;
nếu đã hết hạn thì pass chuyển `EXPIRED`. `NO_SHOW`, `ABORTED` và huỷ không đủ
điều kiện không hoàn lượt.

## Trạng thái Private Room

`BOOKED` được giữ trong schema nhưng không dùng: lịch và chống trùng thuộc booking engine. Chỉ `MAINTENANCE` và `CLOSED` chặn booking tương lai.

```text
AVAILABLE -> IN_USE -> CLEANING -> AVAILABLE
AVAILABLE/CLEANING -> MAINTENANCE -> AVAILABLE
AVAILABLE/CLEANING/MAINTENANCE -> CLOSED -> AVAILABLE
```

Quota reservation cho booking cần thanh toán có flow riêng:

```text
HELD -> CONSUMED   (thanh toán hợp lệ; reserved_minutes -> used_minutes)
HELD -> RELEASED   (payment hold hết hạn hoặc booking chờ tiền bị huỷ)
```

Hai transition đều guarded; `CONSUMED` và `RELEASED` là terminal để callback và cleanup không thể cùng thắng.

## Trạng thái Equipment

```text
ACTIVE -> NEED_MAINTENANCE -> UNDER_MAINTENANCE -> ACTIVE
ACTIVE -> BROKEN -> UNDER_MAINTENANCE -> ACTIVE
ACTIVE -> RETIRED
BROKEN -> RETIRED
```

## Trạng thái Ticket

```text
NEW -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED
IN_PROGRESS -> WAITING_CUSTOMER
WAITING_CUSTOMER -> IN_PROGRESS
WAITING_CUSTOMER -> RESOLVED
```
