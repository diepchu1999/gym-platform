# API dành cho thành viên

> 7 endpoint chỉ đọc. Xem quy ước chung tại [README.md](README.md).

Các endpoint `/api/v1/me/**` và `/api/v1/client/**` yêu cầu realm role `MEMBER` và từ chối token có đồng thời `MEMBER` với `STAFF`. Member identity luôn được resolve từ `jwt.sub`; request không được chọn `memberId` hoặc `memberCode` của người khác.

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/me/profile` | Xem hồ sơ của chính member đang đăng nhập; trạng thái nội bộ bị ánh xạ sang nhãn trung tính hướng khách. | Realm role `MEMBER`; ownership theo `jwt.sub`. | BR-004 | Account không active/chưa liên kết member. Response không làm lộ `BLACKLISTED` hoặc ghi chú nội bộ. |
| `GET /api/v1/me/membership` | Xem membership hiện tại và quyền dùng gói chính của chính member. | Realm role `MEMBER`; ownership theo `jwt.sub`. | BR-001, BR-002, BR-005 | Không có membership phù hợp hoặc account không resolve được member. |
| `GET /api/v1/me/bookings` | Xem danh sách booking của chính member, đã enrich theo từng vertical mà không lộ internal ID. | Realm role `MEMBER`; SQL scope bằng principal member ID. | BR-017 đến BR-024 | Phân trang không hợp lệ hoặc identity account không liên kết member. |
| `GET /api/v1/me/bookings/{bookingCode}` | Xem chi tiết booking nếu và chỉ nếu booking thuộc chính member. | Realm role `MEMBER`; SQL bắt buộc scope owner. | BR-017 đến BR-024 | Trả `404` khi code không tồn tại hoặc thuộc member khác. |
| `GET /api/v1/me/checkins` | Xem lịch sử check-in của chính member với dữ liệu hướng khách. | Realm role `MEMBER`; ownership theo principal member ID. | BR-001 đến BR-003, BR-006, BR-008 | Account không liên kết member hoặc phân trang sai. Response không trả membership ID/device ID. |
| `GET /api/v1/me/entitlements` | Xem class pass, PT pass, private-room quota và massage quota của chính member theo từng section rõ kiểu. | Realm role `MEMBER`; ownership theo `jwt.sub`. | BR-010 đến BR-016, BR-025, BR-060 đến BR-063, BR-069 | Account không liên kết member; entitlement hết hạn vẫn tuân trạng thái từ backend. |
| `GET /api/v1/client/package-plans` | Xem các package plan active dành cho member đã đăng nhập. | Realm role `MEMBER`; không branch scope. | BR-001, BR-002, BR-005 | Token không phải member hoặc có đồng thời role staff; chỉ plan active được trả về. |

API khách không trả CCCD kể cả masked, KYC/student object key, CRM note, audit snapshot, giá vốn, provider transaction, PK nội bộ, user account ID, Keycloak sub, role/permission, employee code hoặc thông tin liên hệ nội bộ của staff.
