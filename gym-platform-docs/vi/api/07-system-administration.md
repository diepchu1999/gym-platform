# API quản trị hệ thống

> 15 endpoint. Xem quy ước chung tại [README.md](README.md).

## Chi nhánh

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/branches` | Tìm chi nhánh theo trạng thái và từ khóa. | `STAFF`; không có permission ứng dụng riêng. | BR-004 | Bộ lọc hoặc phân trang không hợp lệ. |
| `GET /api/v1/admin/branches/lookup` | Lấy danh sách branch active gọn để dùng trong selector. | `STAFF`; không có permission ứng dụng riêng. | BR-004 | Không có xung đột nghiệp vụ đặc thù. |
| `GET /api/v1/admin/branches/{code}` | Xem thông tin một chi nhánh bằng business code. | `STAFF`; không có permission ứng dụng riêng. | BR-004 | Branch không tồn tại. |
| `POST /api/v1/admin/branches` | Tạo branch mới trong catalog tổ chức. | `STAFF`; hiện không có permission ứng dụng riêng. | BR-004 | Code/tên trùng hoặc dữ liệu branch không hợp lệ. |

## Staff và phân quyền

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/staff` | Tìm staff theo trạng thái, từ khóa và branch assignment. | `STAFF`; không có permission ứng dụng riêng. | Không có BR riêng. | Bộ lọc/phân trang không hợp lệ. |
| `GET /api/v1/admin/staff/{employeeCode}` | Xem hồ sơ và assignment của một staff. | `STAFF`; không có permission ứng dụng riêng. | Không có BR riêng. | Employee code không tồn tại. |
| `POST /api/v1/admin/staff` | Tạo hồ sơ staff; chưa tự tạo Keycloak account. | `STAFF_MANAGE`; global. | Không có BR riêng. | Phone/email/employee code trùng hoặc dữ liệu hồ sơ không hợp lệ. |
| `POST /api/v1/admin/staff/{employeeCode}/assignments` | Gán role cho staff tại branch hoặc global tùy request. | `RBAC_MANAGE`; branch-scoped khi có branch, global khi assignment global. | Không có BR riêng. | Staff/role/branch không tồn tại, assignment trùng hoặc role/branch scope không phù hợp. |
| `PUT /api/v1/admin/staff/{employeeCode}/user-account` | Tạo/liên kết identity account của staff với Keycloak user. | `STAFF_MANAGE`; global. | Không có BR riêng. | Username/email/sub đã thuộc account khác, staff đã liên kết sai account hoặc Keycloak lỗi. |

## Danh tính và quyền của phiên đăng nhập

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/me` | Trả danh tính staff, assignment, permission và trạng thái global/branch/unassigned để SPA dựng navigation. | Realm role `STAFF`; resolve từ `jwt.sub`. | Không có BR riêng. | Sub chưa liên kết staff active hoặc account/assignment không còn hợp lệ. |

## Audit log

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/audit-logs` | Tìm audit append-only theo branch, actor, action, entity và thời gian. | `AUDIT_VIEW`; theo branch. | Không có BR riêng. | Branch/bộ lọc không hợp lệ; raw snapshot nhạy cảm không được tạo từ đầu. |

## Outbox relay

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/outbox-events/summary` | Xem tổng quan số event theo trạng thái để vận hành relay. | `OUTBOX_VIEW`; global. | Không có BR riêng. | Thiếu quyền global. |
| `GET /api/v1/admin/outbox-events` | Tìm event theo trạng thái, aggregate, loại và thời gian; không trả raw payload mặc định. | `OUTBOX_VIEW`; global. | Không có BR riêng. | Bộ lọc/phân trang không hợp lệ. |
| `GET /api/v1/admin/outbox-events/{eventId}` | Xem metadata và lỗi xử lý của một outbox event kỹ thuật. | `OUTBOX_VIEW`; global. | Không có BR riêng. | Event UUID không tồn tại. |
| `POST /api/v1/admin/outbox-events/{eventId}/retry` | Đưa event `FAILED` về `PENDING` để relay thử lại từ đầu chu kỳ. | `OUTBOX_RETRY`; global, chỉ dành cho vận hành có thẩm quyền. | Không có BR riêng. | Event không `FAILED`, event không tồn tại hoặc retry đồng thời. |
