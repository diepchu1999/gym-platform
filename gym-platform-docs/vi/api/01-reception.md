# API lễ tân và tiếp đón

> 27 endpoint. Xem quy ước chung tại [README.md](README.md).

## Thành viên

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/members` | Tìm thành viên theo từ khóa, trạng thái hoặc chi nhánh để phục vụ tại quầy. | `STAFF`; không có permission ứng dụng riêng. | BR-004 | Bộ lọc hoặc phân trang không hợp lệ. |
| `GET /api/v1/admin/members/{code}` | Xem hồ sơ vận hành của một thành viên bằng mã member. | `STAFF`; không có permission ứng dụng riêng. | BR-004 | Không tồn tại mã member. |
| `POST /api/v1/admin/members` | Đăng ký member mới và gắn home branch đã chọn tại quầy. | `MEMBER_CREATE`; theo home branch. | BR-004 | Phone/email trùng, branch không hoạt động hoặc dữ liệu hồ sơ không hợp lệ. |
| `PATCH /api/v1/admin/members/{code}` | Sửa thông tin hồ sơ; khi đổi home branch phải có quyền ở cả chi nhánh cũ và mới. | `MEMBER_MANAGE`; home branch cũ và mới. | BR-004 | Phone/email trùng, member không tồn tại hoặc thiếu quyền tại một trong hai branch. |
| `PATCH /api/v1/admin/members/{code}/status` | Chuyển trạng thái member theo luồng quản trị cho phép. | `MEMBER_STATUS_MANAGE`; theo home branch hiện tại. | Không có BR riêng. | Transition trạng thái không hợp lệ; đường này không dùng để khôi phục member. |
| `POST /api/v1/admin/members/{code}/restore` | Khôi phục member `INACTIVE` hoặc `SUSPENDED` về `ACTIVE` khi quản lý đã có lý do. | `MEMBER_STATUS_RESTORE`; theo home branch. | BR-067 | Member `BLACKLISTED`, đang `ACTIVE`, trạng thái không hỗ trợ hoặc race với thay đổi khác. |
| `POST /api/v1/admin/members/{code}/user-account` | Cấp hoặc gửi lại lời mời tài khoản Keycloak cho member có email hợp lệ. | `MEMBER_ACCOUNT_PROVISION`; theo home branch. | Không có BR riêng. | Thiếu email, phone/account đã liên kết sai, role Keycloak không hợp lệ hoặc dữ liệu đổi trong lúc provisioning. |

## KYC CCCD và xác minh sinh viên

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `POST /api/v1/admin/members/{memberCode}/kyc-requests` | Gửi một yêu cầu KYC mới bằng object key ảnh giấy tờ; dùng khi đăng ký trial hoặc cần xác minh lại. | `MEMBER_MANAGE`; theo home branch member. | BR-006, BR-007 | Member đã có KYC được duyệt, đang có yêu cầu chờ xử lý, CCCD đã dùng hoặc object key là URL/không hợp lệ. |
| `GET /api/v1/admin/members/{memberCode}/kyc-requests` | Xem lịch sử các yêu cầu KYC của member để xử lý tại quầy. | `KYC_APPROVE`; theo home branch member. | BR-006, BR-007 | Member không tồn tại hoặc không thuộc phạm vi branch được phép. |
| `GET /api/v1/admin/kyc-requests/{requestCode}` | Xem chi tiết một yêu cầu KYC bằng mã yêu cầu. | `KYC_APPROVE`; theo home branch của yêu cầu. | BR-006, BR-007 | Mã yêu cầu không tồn tại hoặc vượt phạm vi branch. |
| `POST /api/v1/admin/kyc-requests/{requestCode}/approve` | Duyệt KYC sau khi đối chiếu giấy tờ; có thể đưa member sang `ACTIVE` theo guarded lifecycle. | `KYC_APPROVE`; theo home branch. | BR-006, BR-007 | Yêu cầu không còn `PENDING`, CCCD đã được duyệt cho người khác hoặc member không còn đủ điều kiện lifecycle. |
| `POST /api/v1/admin/kyc-requests/{requestCode}/reject` | Từ chối KYC và lưu lý do review. | `KYC_APPROVE`; theo home branch. | BR-006 | Yêu cầu không còn `PENDING` hoặc thao tác đồng thời đã xử lý trước. |
| `POST /api/v1/admin/kyc-requests/{requestCode}/request-resubmit` | Yêu cầu member nộp lại hồ sơ KYC và ghi lý do cần bổ sung. | `KYC_APPROVE`; theo home branch. | BR-006 | Yêu cầu không còn ở trạng thái cho phép review hoặc đã được xử lý. |
| `POST /api/v1/admin/members/{memberCode}/student-verifications` | Gửi yêu cầu xác minh sinh viên với object key thẻ sinh viên. | `MEMBER_MANAGE`; theo home branch member. | Không có BR riêng. | Đang có yêu cầu chờ xử lý, object key không hợp lệ hoặc member không tồn tại. |
| `GET /api/v1/admin/members/{memberCode}/student-verifications` | Xem lịch sử xác minh sinh viên của member. | `KYC_APPROVE`; theo home branch member. | Không có BR riêng. | Member không tồn tại hoặc vượt phạm vi branch. |
| `GET /api/v1/admin/student-verifications/{verificationCode}` | Xem chi tiết một hồ sơ xác minh sinh viên. | `KYC_APPROVE`; theo home branch của hồ sơ. | Không có BR riêng. | Mã xác minh không tồn tại hoặc vượt phạm vi branch. |
| `POST /api/v1/admin/student-verifications/{verificationCode}/approve` | Duyệt tư cách sinh viên và chốt ngày hết hiệu lực. | `KYC_APPROVE`; theo home branch. | Không có BR riêng. | Hồ sơ không còn `PENDING`, ngày hết hiệu lực không hợp lệ hoặc race review. |
| `POST /api/v1/admin/student-verifications/{verificationCode}/reject` | Từ chối hồ sơ sinh viên và lưu lý do. | `KYC_APPROVE`; theo home branch. | Không có BR riêng. | Hồ sơ không còn `PENDING` hoặc đã được xử lý đồng thời. |

## Trial và membership

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `POST /api/v1/admin/members/{memberCode}/trial` | Cấp trial 7 ngày sau khi KYC đã được duyệt, tại sale branch được chọn. | `PACKAGE_SELL`; theo sale branch. | BR-005 đến BR-011 | KYC chưa duyệt, member/trial/CCCD đã dùng trial, plan trial sai cấu hình hoặc member bị khóa. |
| `GET /api/v1/admin/members/{memberCode}/memberships` | Xem toàn bộ membership của member để hỗ trợ tại quầy. | `STAFF`; không có permission ứng dụng riêng. | BR-001, BR-002 | Member không tồn tại. |
| `GET /api/v1/admin/memberships/{code}` | Xem chi tiết một membership bằng business code. | `STAFF`; không có permission ứng dụng riêng. | BR-001, BR-002 | Membership không tồn tại. |
| `PATCH /api/v1/admin/memberships/{code}/status` | Thực hiện transition vận hành được cho phép; không được kích hoạt membership thay cho thanh toán. | `PACKAGE_SELL`; theo sale branch. | BR-043, BR-046 | Transition không hợp lệ, đặc biệt mọi đường admin tới `ACTIVE` bị chặn. |

## Check-in và quyền lợi lớp nhóm

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/members/{memberCode}/checkins` | Xem lịch sử check-in của một member. | `STAFF`; không có permission ứng dụng riêng. | BR-001 đến BR-003, BR-008 | Member không tồn tại hoặc phân trang không hợp lệ. |
| `GET /api/v1/admin/branches/{branchCode}/checkins` | Xem lịch sử check-in phát sinh tại một chi nhánh. | `CHECKIN_SUPPORT`; theo check-in branch. | BR-003, BR-004 | Branch không tồn tại, không có quyền tại branch hoặc bộ lọc không hợp lệ. |
| `POST /api/v1/checkins/qr-tokens` | Phát QR token ngắn hạn, một lần, cho member check-in tại branch. | `CHECKIN_SUPPORT`; theo check-in branch. | BR-001 đến BR-003, BR-006, BR-008 | Member/membership không đủ điều kiện, branch không hoạt động, rate limit hoặc không tạo được nonce. |
| `POST /api/v1/checkins/scan` | Quét token tại cửa, áp chính sách check-in và luôn ghi checkin log kể cả khi bị từ chối. | `CHECKIN_SUPPORT`; theo check-in branch. | BR-001 đến BR-003, BR-006, BR-008, BR-009 | QR sai/hết hạn/đã dùng, branch không khả dụng, member bị chặn, gói hết hạn, trial thiếu KYC hoặc vượt giới hạn ngày. |
| `GET /api/v1/admin/members/{memberCode}/entitlements/group-class` | Xem pass lớp nhóm và quyền trial để lễ tân chọn đúng entitlement khi đặt lớp. | `BOOKING_MANAGE`; `branchCode` chỉ scope quyền nhân viên, pass không bị giới hạn theo branch. | BR-010, BR-026 | Branch/member không tồn tại, thiếu quyền branch hoặc entitlement đã hết hiệu lực sau race. |
