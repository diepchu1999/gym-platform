# Module: Member + KYC

> Bản tiếng Việt (canonical). English: [`../../en/modules/member-kyc.md`](../../en/modules/member-kyc.md).

## Mục đích
Quản lý hồ sơ member, chuyển đổi lead, KYC CCCD, xác minh sinh viên và điều kiện trial.

## Tác nhân (Actors)
- Member
- Receptionist
- CSKH
- Branch Manager
- Super Admin

## Tính năng chính
- Đăng ký member online.
- Đăng ký member tại quầy.
- Quản lý hồ sơ member.
- Upload CCCD cho KYC.
- Duyệt/từ chối/yêu cầu nộp lại KYC.
- Upload thẻ sinh viên cho xác minh sinh viên.
- Duyệt/từ chối xác minh sinh viên.
- Theo dõi sử dụng trial theo CCCD.
- Theo dõi trạng thái và lịch sử member.

## Quy tắc nghiệp vụ
- Trial yêu cầu KYC CCCD được duyệt.
- Một CCCD chỉ dùng trial một lần.
- Một member chỉ dùng trial một lần, kể cả khi có thể nộp CCCD khác.
- Trial miễn phí 7 ngày.
- Trial cho 1 check-in/ngày.
- Trial gồm 1 buổi group class.
- Giảm giá sinh viên yêu cầu xác minh sinh viên được duyệt.
- Không lưu hoặc trả CCCD đầy đủ. Response chỉ trả số đã che.
- CCCD chuẩn hóa được băm bằng HMAC-SHA256 với `KYC_IDENTITY_PEPPER` để phát hiện trùng.
- `KYC_IDENTITY_PEPPER` là secret cố định vĩnh viễn: không commit, không log và không
  tự ý thay đổi sau khi đã có dữ liệu. Đổi key làm mất khả năng so trùng với toàn bộ
  hash đã lưu; nếu key bị lộ, miền CCCD 12 chữ số vẫn có thể bị brute-force.

## Trường dữ liệu gợi ý

Member:
- id, code, full_name, phone, email, gender, date_of_birth, home_branch_id, status, created_at, updated_at

KYC Request:
- id, request_code, member_id, identity_type, identity_number_masked, identity_number_hash, front_image_key, back_image_key, status, submitted_at, reviewed_by, reviewed_at, rejection_reason

Student Verification:
- id, verification_code, member_id, school_name, student_card_image_key, status, expired_at, reviewed_by, reviewed_at

Trial Usage:
- id, member_id, identity_number_hash, trial_started_at, trial_ended_at, status

## Gợi ý API
- `POST /api/v1/admin/members`
- `GET /api/v1/admin/members/{code}`
- `PATCH /api/v1/admin/members/{code}`
- `PATCH /api/v1/admin/members/{code}/status`
- `POST /api/v1/admin/members/{memberCode}/kyc-requests`
- `GET /api/v1/admin/members/{memberCode}/kyc-requests`
- `GET /api/v1/admin/kyc-requests/{requestCode}`
- `POST /api/v1/admin/kyc-requests/{requestCode}/approve`
- `POST /api/v1/admin/kyc-requests/{requestCode}/reject`
- `POST /api/v1/admin/kyc-requests/{requestCode}/request-resubmit`
- `POST /api/v1/admin/members/{memberCode}/student-verifications`
- `GET /api/v1/admin/members/{memberCode}/student-verifications`
- `GET /api/v1/admin/student-verifications/{verificationCode}`
- `POST /api/v1/admin/student-verifications/{verificationCode}/approve`
- `POST /api/v1/admin/student-verifications/{verificationCode}/reject`
- `POST /api/v1/admin/members/{memberCode}/trial`
- `POST /api/v1/admin/members/{memberCode}/user-account`
- `POST /api/v1/admin/members/{memberCode}/restore`

Khôi phục status yêu cầu `MEMBER_STATUS_RESTORE`, lý do bắt buộc và audit.
Chỉ `INACTIVE`/`SUSPENDED` được về `ACTIVE`; `BLACKLISTED` bị chặn cứng. Action
không tự kích hoạt lại membership hoặc hợp đồng.

## Tài khoản đăng nhập member (P10.1)

- Tài khoản không tự sinh khi tạo member. Receptionist/manager bấm cấp riêng với
  `MEMBER_ACCOUNT_PROVISION` tại home branch để không làm giao dịch tạo member phụ
  thuộc Keycloak và không tạo account rác.
- Giai đoạn đầu chỉ cấp khi member có email hợp lệ. Username Keycloak là phone đã
  chuẩn hoá dạng `0...`; realm cho phép đăng nhập bằng username hoặc email.
- Backend tự gán duy nhất role `MEMBER`, sau đó Keycloak gửi email yêu cầu
  `VERIFY_EMAIL` + `UPDATE_PASSWORD`. Backend không nhận, lưu hoặc gửi mật khẩu.
- Endpoint idempotent: gọi lại với member đã link sẽ re-invite. Nếu Keycloak thành
  công nhưng DB lỗi, retry dùng attribute `memberCode` để nối tiếp thay vì tạo user mới.
- Response phân biệt `setupEmailStatus=REQUESTED` với `RETRY_REQUIRED`. Trạng thái
  thứ hai nghĩa là account đã link nhưng email chưa gửi được; lễ tân gọi lại cùng
  endpoint sau khi sửa SMTP/Keycloak, không tạo account mới.
- Member đã link account không được đổi phone bằng PATCH hồ sơ cho tới khi có
  workflow đồng bộ Keycloak. TODO epic sau: SMS action-link cho hồ sơ không email.
- Audit provision/re-invite không chứa phone, email, Keycloak sub, token hay secret.

## Member self-service chỉ đọc (P10.2)

- Các endpoint member là `GET /api/v1/me/profile`, `/membership`, `/checkins`,
  `/bookings`, `/bookings/{bookingCode}` và `/entitlements`. Tất cả chỉ nhận JWT
  `sub`; request không nhận `memberId` hay `memberCode`.
- `MemberPrincipalService` ánh xạ `sub -> memberId`. Truy vấn booking detail bắt
  buộc đồng thời khớp business code và `member_id`; member dùng code của người khác
  nhận 404 để không xác nhận tài nguyên đó tồn tại.
- List booking dùng `count(*) OVER()`, một batch query branch và tối đa một batch
  query cho mỗi vertical có trên trang. Một trang có tối đa 6 query, không tăng theo
  số booking; trang rỗng chỉ chạy query booking.
- Entitlement tách thành `groupClassPasses`, `ptSessionPasses`,
  `privateRoomQuota` và `massageQuota` vì pass theo lượt, quota tháng và quota tuần
  có contract khác nhau.
- Profile không trả `MemberStatus` thô. `ACTIVE` giữ nguyên;
  `INACTIVE`/`SUSPENDED`/`BLACKLISTED` cùng trả `ACCESS_RESTRICTED` và hướng dẫn
  liên hệ quầy. Không trả `statusReason` hoặc nhãn đánh giá nội bộ.
- Member đang bị hạn chế vẫn đọc được dữ liệu của chính mình; chỉ identity account
  phải còn `ACTIVE`. P10.2 không thay đổi status-flow và không mở đường chuyển lại
  `ACTIVE`.

## Phân quyền cập nhật member
- `MEMBER_MANAGE`: sửa hồ sơ và submit KYC tại quầy; cấp cho Operation Manager,
  Branch Manager, Customer Care và Receptionist.
- `MEMBER_STATUS_MANAGE`: đổi status theo status-flow; chỉ cấp cho Operation Manager và Branch Manager.
- Đổi home branch yêu cầu `MEMBER_MANAGE` ở cả chi nhánh hiện tại và chi nhánh mới.
- Cross-module `MemberLifecycle` chỉ expose intent hẹp; không có setter status tùy ý.
- Khi membership trả phí chuyển `PENDING_PAYMENT -> ACTIVE`, membership gọi
  `MemberLifecycle.markActiveOnMembershipActivation`. Việc nâng member chỉ hợp lệ từ
  `REGISTERED`/`KYC_PENDING`; không tự mở khóa `INACTIVE`/`SUSPENDED`/`BLACKLISTED`.

## Contract KYC hiện tại (S2)
- Submit và sửa hồ sơ yêu cầu `MEMBER_MANAGE` tại home branch của member.
- Đọc/approve/reject/request-resubmit KYC yêu cầu `KYC_APPROVE` tại home branch.
- Approve/reject/resubmit resolve `reviewed_by` từ JWT subject qua
  `BranchAuthorizationService`; controller không tự lookup account/staff.
- `frontImageKey`/`backImageKey` là object key bắt buộc, tối đa 255 ký tự và
  không được là URL `http(s)`.
- Submit tạo dòng mới. Sau `REJECTED`/`REQUEST_RESUBMIT`, lần nộp tiếp theo giữ
  nguyên dòng cũ để bảo toàn audit trail.
- Không cho submit request mới nếu member đã có KYC `APPROVED`.
- Partial unique index chặn nhiều request `PENDING` cho cùng member.
- Approve là guarded update `PENDING -> APPROVED`; unique index ở PostgreSQL
  quyết định CCCD trùng trong race và trả conflict 409.
- Audit log cho approve/reject/resubmit thuộc P8; S2 chỉ giữ `reviewed_by`,
  `reviewed_at` và TODO tích hợp audit, không tự nhét implementation P8.
- CCCD masked chỉ giữ 4 số cuối, ví dụ `********1234`.

## Contract student verification (S3)
- Submit dùng `MEMBER_MANAGE`; đọc/approve/reject dùng `KYC_APPROVE` tại home branch.
- `studentCardImageKey` là object key bắt buộc, tối đa 255 ký tự và không nhận URL `http(s)`.
- Partial unique index chặn nhiều verification `PENDING` cho cùng member.
- Approve/reject chỉ chuyển atomically từ `PENDING`; request cạnh tranh nhận conflict.
- Approve mặc định `expiredAt = reviewedAt + 1 năm`; client có thể truyền ISO datetime
  tương lai để override.
- Approve chỉ set `member.is_student=true` khi member ở `REGISTERED`,
  `KYC_PENDING`, `ACTIVE` hoặc `INACTIVE`; không cập nhật `LEAD`, `SUSPENDED`,
  `BLACKLISTED`.

## Contract trial activation (S4)
- Body bắt buộc có `saleBranchCode`; người thao tác phải có `PACKAGE_SELL` tại chi
  nhánh bán.
- Member phải có KYC `APPROVED`. KYC chỉ ghi `kyc.trial_usage`, sau đó gọi
  `membership.api.MembershipProvisioning`; không ghi trực tiếp schema `membership`.
- Plan lấy từ `TRIAL_PACKAGE_PLAN_CODE` (mặc định local `PP-TRIAL`) và phải đang
  active, loại `TRIAL`, giá 0, thời hạn 7 ngày, giới hạn 1 check-in/ngày.
- Membership trial được tạo trực tiếp ở trạng thái `ACTIVE`; module membership gọi
  `MemberLifecycle.markActiveOnMembershipActivation`. Lifecycle không mở khóa member
  `INACTIVE`/`SUSPENDED`/`BLACKLISTED`.
- PostgreSQL là chốt race: `UNIQUE(identity_number_hash)` bảo đảm một CCCD chỉ trial
  một lần và `ux_trial_member_once(member_id)` bảo đảm một member chỉ trial một lần.
  Cả `EXPIRED`/`CONVERTED`/`CANCELLED` vẫn giữ dòng lịch sử nên không được cấp lại.
- TODO(P8 audit): ghi audit cho thao tác cấp trial khi module audit được triển khai.

## Edge cases
- Cùng phone đã dùng bởi member hiện hữu.
- CCCD đã dùng trial.
- KYC bị từ chối và member upload lại.
- Member cố kích hoạt trial trước khi KYC được duyệt.
- Nhân viên cố xem CCCD đầy đủ khi không có quyền.
- Xác minh sinh viên hết hạn.

## Tests
- Đăng ký member thành công.
- Từ chối phone/email trùng theo quy tắc.
- Nộp KYC.
- Duyệt KYC.
- Từ chối KYC.
- Chặn trial lần 2 với cùng CCCD.
- Chặn trial lần 2 với cùng member dù dùng CCCD khác.
- Che CCCD trong response thông thường.
