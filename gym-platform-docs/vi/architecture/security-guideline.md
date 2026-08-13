# Hướng dẫn Bảo mật

> Bản tiếng Việt (canonical). English: [`../../en/architecture/security-guideline.md`](../../en/architecture/security-guideline.md).

## Xác thực
Dùng xác thực dựa trên JWT/session theo quyết định kiến trúc cuối (xem ADR-0006: Keycloak).

Tách user account khỏi member profile và staff profile.

### Biên token staff/member

Mọi API phải thuộc một namespace đã khai báo; rule cuối của Spring Security là
`denyAll`, không phải `authenticated`:

| Namespace hiện có | Điều kiện |
|---|---|
| `/actuator/health`, `/actuator/info`, `/actuator/prometheus` | Public, đúng path |
| `POST /api/v1/payments/callback/*` | Public ở lớp JWT; callback tự xác minh HMAC |
| `/api/v1/admin/**` | Có `STAFF`, không có `MEMBER` |
| `/api/v1/checkins/**` | Có `STAFF`, không có `MEMBER` |
| `/api/v1/me/**` | Có `MEMBER`, không có `STAFF` |
| `/api/v1/client/**` | Có `MEMBER`, không có `STAFF` |
| Mọi path khác | Từ chối |

Endpoint claim dành cho staff là `GET /api/v1/admin/me`; path cũ
`GET /api/v1/me` không còn dùng. Token vô tình có cả `STAFF` và `MEMBER` bị 403 ở
cả hai phía. Một principal Keycloak không được liên kết với hai `account_type`;
người vừa là staff vừa là member dùng hai tài khoản riêng.

Trước khi đổi matcher phải lập inventory toàn bộ endpoint. Integration test runtime
phải phủ từng namespace và kiểm endpoint mới không nằm ngoài inventory. R6 trong
`ArchitectureRulesTest` chỉ nhắc controller `/me` phải nằm trong package member và
request không nhận `memberId`/`memberCode`; R6 **không** thay thế `denyAll`, test
security runtime hoặc owner predicate trong SQL.

### Member identity và chống IDOR

- `MemberPrincipalService` resolve duy nhất từ JWT `sub` qua account `MEMBER` đang
  `ACTIVE`, sau đó tìm member bằng `user_account_id`.
- Request `/api/v1/me/**` tuyệt đối không nhận `memberId` hoặc `memberCode` từ
  path/query/body. List luôn dùng member ID đã resolve từ token.
- Detail có thể nhận business code của tài nguyên (ví dụ booking code), nhưng SQL
  bắt buộc có đồng thời `resource_code = :code AND member_id = :principalMemberId`.
- Member A dùng code của member B phải nhận 404, không phải 403, để không xác nhận
  tài nguyên của B tồn tại.
- Member không dùng `rbac_role`/`rbac_permission`; role realm `MEMBER` là cổng thô,
  owner predicate là chốt phân quyền thật.

### Cấp tài khoản member

- Chỉ lễ tân/quản lý có `MEMBER_ACCOUNT_PROVISION` tại home branch được gọi
  `POST /api/v1/admin/members/{memberCode}/user-account`.
- Action idempotent: lần đầu tạo/link account; lần sau gửi lại email thiết lập.
  Keycloak user được nhận diện bằng username canonical và attribute `memberCode`.
- API trả `setupEmailStatus=REQUESTED` khi Keycloak đã nhận yêu cầu gửi email.
  Nếu account đã link nhưng Keycloak/SMTP không gửi được, API vẫn trả thành công
  với `setupEmailStatus=RETRY_REQUIRED`; lễ tân gọi lại cùng action để re-invite,
  không hiểu nhầm là account chưa tạo.
- Chỉ hồ sơ có email hợp lệ được cấp account. Keycloak gửi `VERIFY_EMAIL` và
  `UPDATE_PASSWORD`; API không nhận hay sinh mật khẩu.
- Service account `gym-api-provisioning` là confidential client, secret lấy từ
  environment và chỉ có role `realm-management.manage-users`.
- Nếu Keycloak đã tạo user nhưng transaction DB thất bại, lần retry tìm lại đúng
  user bằng username + `memberCode` rồi hoàn tất link; không tạo user thứ hai.
- Phone member lưu canonical dạng `0...`; input `+84...` được đổi về cùng dạng để
  unique index phát hiện trùng. Khi account đã link, chặn đổi phone cho tới khi có
  workflow đồng bộ Keycloak. TODO epic sau: SMS action-link cho member không email
  và workflow đổi login identifier.
- Audit thao tác provision và re-invite; không ghi Keycloak sub, mật khẩu, token hay
  secret vào snapshot.
- Backlog frontend/security: tắt Direct Access Grant của `gym-admin-web` cùng đợt
  chuyển admin web hoàn toàn sang Authorization Code + PKCE; P10 không tự đổi client này.

## Phân quyền
Dùng RBAC theo phạm vi chi nhánh.

Ví dụ:
- Super Admin truy cập mọi chi nhánh.
- Branch Manager chỉ truy cập chi nhánh được gán.
- Receptionist tạo member, bán gói, check-in khách, và bán POS tại chi nhánh được gán.
- PT xem lịch và khách của mình.
- PT không thấy ai đã đánh giá mình.
- Manager thấy tác giả đánh giá để xử lý nội bộ.

### Quy ước migration permission

- Mỗi migration tạo permission **MỚI** phải grant tường minh permission đó cho
  `SUPER_ADMIN` trong cùng migration. `CROSS JOIN` ở `V005` chỉ phủ các permission
  đã tồn tại tại thời điểm `V005` chạy; nó không tự phủ permission thêm sau này.
- Migration backfill có thể dùng `CROSS JOIN` toàn bộ permission catalog với role
  `SUPER_ADMIN` và `ON CONFLICT DO NOTHING`, nhưng không thay thế quy ước grant
  tại migration tạo permission.

### Checklist AI ĐỌC / AI GHI cho endpoint mới

Trước khi chốt permission của mỗi endpoint:

- **AI ĐỌC:** liệt kê các role thực tế phải xem được dữ liệu của endpoint.
- **AI GHI:** liệt kê riêng các role được tạo, sửa, chuyển trạng thái hoặc thực
  hiện hành động nhạy cảm; không mặc định quyền đọc đồng nghĩa quyền ghi.
- Đối chiếu cả hai danh sách với actor/use case trong `modules/*.md`; xác nhận
  migration grant đủ role nghiệp vụ và luôn bao gồm `SUPER_ADMIN` cho permission
  mới.

## Dữ liệu nhạy cảm
Dữ liệu nhạy cảm:
- Số CCCD.
- Ảnh CCCD.
- Ảnh thẻ sinh viên.
- Dữ liệu thanh toán.
- Dữ liệu hợp đồng.
- Tác giả đánh giá.

Quy tắc:
- Không expose dữ liệu nhạy cảm cho vai trò không có quyền.
- Lưu file ở object storage với truy cập private.
- Dùng signed URL cho truy cập tạm thời nếu cần.
- Che CCCD trong hầu hết response UI.
- Audit mọi hành động duyệt/từ chối KYC.
- Audit snapshot tuyệt đối không chứa CCCD/hash, token, secret/password, dữ liệu
  thẻ hoặc object key của tài liệu nhạy cảm. Chỉ truyền object có kiểu qua
  `audit.api.AuditRecorder`, không ghép raw JSON.
- Đọc audit bắt buộc `AUDIT_VIEW` theo `branchCode`. Không audit mọi list/detail
  thông thường; audit các lần xem/tải tài liệu KYC, tài liệu hợp đồng và export
  dữ liệu khi các endpoint đó được triển khai.
- Không lưu CCCD đầy đủ. Dùng HMAC-SHA256 với `KYC_IDENTITY_PEPPER` cố định để
  phát hiện trùng; pepper là secret vĩnh viễn, không commit/log/rotate tùy tiện.
- Nếu pepper bị lộ, CCCD 12 chữ số vẫn có thể bị brute-force, vì vậy phải quản lý
  pepper như credential production.

### Checklist response self-service

Response member self-service tuyệt đối không trả:

- CCCD, kể cả dạng masked; object key KYC hoặc thẻ sinh viên.
- Ghi chú CRM/CSKH và audit snapshot.
- Giá vốn, provider transaction hoặc dữ liệu thẻ/thanh toán nội bộ.
- PK database, `user_account_id`, Keycloak `sub`, role hoặc permission.
- Employee code, contact nội bộ hoặc dữ liệu riêng của staff.
- Nhãn hoặc trạng thái nội bộ mang tính đánh giá. Tên field an toàn như `status`
  không làm giá trị nội bộ trở nên phù hợp với khách; đặc biệt không trả
  `BLACKLISTED` qua API member.

Chỉ lấy dữ liệu cần hiển thị qua cổng đọc hẹp của từng module; không lấy dữ liệu
nhạy cảm lên rồi mới lọc ở response/log/cache/trace.

API member ánh xạ `INACTIVE`/`SUSPENDED`/`BLACKLISTED` thành một trạng thái trung
tính `ACCESS_RESTRICTED` kèm hướng dẫn liên hệ quầy. Kiểm tra tự động theo denylist
chỉ bắt được lỗi cấu trúc; review contract vẫn phải kiểm tra ý nghĩa của từng field.

Hai lưu ý contract đã được duyệt:

- `/me/checkins` dùng chung `list_checkins_by_member_id.sql` với luồng staff.
  `MemberCheckinRef` là ranh giới chủ động loại `membership_id` và `device_id`;
  khi sửa SQL hoặc projection check-in phải giữ nguyên ranh giới này.
- `massage_service.internal_duration_minutes` được phép xuất hiện trong response
  member dưới tên `durationMinutes`: khách cần biết thời lượng buổi massage.
  BR-040 coi đây là cấu hình vận hành nội bộ, không phải dữ liệu mật.

## Bảo mật QR

- `/api/v1/admin/me` và trạng thái nút/route ở frontend chỉ là dữ liệu hỗ trợ UX;
  tuyệt đối không thay thế authorization backend theo permission + chi nhánh.
- Response scan tại quầy chỉ được enrich `memberCode`, `fullName`, `checkinType`.
  Có thể trả danh tính cho kết quả deny khi nonce đã resolve được member; QR không
  tồn tại trả null. Cấm ảnh CCCD và mọi KYC object key.
- QR token nên hết hạn trong 30–60 giây.
- QR token nên gồm nonce hoặc định danh dùng-một-lần.
- Phát QR tại quầy yêu cầu `CHECKIN_SUPPORT` theo `branchCode`.
- PostgreSQL guarded atomic update là chốt duy nhất đánh dấu nonce đã dùng; Redis
  không lưu/xóa nonce.
- Policy deny không consume token và không để lại duplicate lock.
- Chặn quét trùng trong 3–5 phút.
- Không nhúng dữ liệu nhạy cảm của member trực tiếp vào QR.

## Bảo mật Thanh toán
- Xác minh chữ ký callback khi nhà cung cấp hỗ trợ.
- Dùng idempotency theo provider transaction id/order code.
- Không bao giờ xử lý cùng một payment callback hai lần.
- Audit hoàn tiền và xác nhận thanh toán thủ công.

## Upload File
- Validate loại và kích thước file.
- Lưu metadata file gốc.
- Quét file nếu hạ tầng hỗ trợ.
- Không bao giờ expose path lưu trữ thô ra public.
