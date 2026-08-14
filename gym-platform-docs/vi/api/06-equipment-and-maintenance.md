# API thiết bị và bảo trì

> 15 endpoint. Xem quy ước chung tại [README.md](README.md). Thiết bị là tài sản đơn chiếc có mã, không dùng mô hình số lượng tồn kho.

## Tài sản thiết bị

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/equipment/assets` | Tìm thiết bị theo branch, phòng/khu vực, loại và trạng thái. | `MAINTENANCE_VIEW`; theo branch. | BR-052 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/equipment/assets/{assetCode}` | Xem mã QR, vị trí, trạng thái và lịch bảo trì kế tiếp của thiết bị. | `MAINTENANCE_VIEW`; theo branch tài sản. | BR-052 | Asset không tồn tại hoặc vượt phạm vi branch. |
| `POST /api/v1/admin/equipment/assets` | Đăng ký tài sản mới tại branch, có thể gắn phòng cùng branch. | `MAINTENANCE_MANAGE`; theo branch. | BR-052 | QR/code trùng, room sai branch hoặc dữ liệu tài sản không hợp lệ. |
| `PUT /api/v1/admin/equipment/assets/{assetCode}` | Cập nhật thông tin, vị trí và lịch bảo trì của tài sản. | `MAINTENANCE_MANAGE`; theo branch. | BR-052 | Asset/room không tồn tại, room khác branch hoặc cập nhật đồng thời. |
| `PATCH /api/v1/admin/equipment/assets/{assetCode}/status` | Chuyển trạng thái vận hành của thiết bị theo luồng cho phép. | `MAINTENANCE_MANAGE`; theo branch. | BR-052 | Transition không hợp lệ hoặc ticket đang xử lý làm trạng thái thay đổi. |

## Báo hỏng

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `POST /api/v1/admin/equipment/assets/{assetCode}/issues/staff` | Nhân viên báo sự cố thiết bị trực tiếp và tạo maintenance ticket. | `MAINTENANCE_REPORT`; theo branch. | BR-053 | Asset không thuộc branch, đã retired hoặc mô tả sự cố thiếu. |
| `POST /api/v1/admin/equipment/assets/{assetCode}/issues/member` | Lễ tân nhập hộ sự cố do member báo, lưu cả member reporter và staff nhập liệu. | `MAINTENANCE_REPORT`; theo branch. | BR-053 | Member/asset không tồn tại, asset sai branch hoặc nội dung thiếu. |

## Maintenance ticket

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/equipment/maintenance-tickets` | Tìm ticket bảo trì theo branch, trạng thái, priority, asset và assignee. | `MAINTENANCE_VIEW`; theo branch. | BR-053, BR-054 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/equipment/maintenance-tickets/{ticketCode}` | Xem sự cố, assignee, chi phí và cách xử lý của ticket. | `MAINTENANCE_VIEW`; theo branch ticket. | BR-054 | Ticket không tồn tại hoặc vượt scope. |
| `POST /api/v1/admin/equipment/maintenance-tickets/{ticketCode}/assign` | Gán ticket `NEW` cho maintenance staff active tại branch. | `MAINTENANCE_MANAGE`; theo branch. | BR-054 | Assignee không thuộc branch/không active hoặc ticket không `NEW`. |
| `POST /api/v1/admin/equipment/maintenance-tickets/{ticketCode}/start` | Bắt đầu sửa chữa, chuyển thiết bị/ticket sang trạng thái đang bảo trì. | `MAINTENANCE_MANAGE`; theo branch. | BR-052, BR-054 | Ticket chưa assigned hoặc trạng thái asset không cho bắt đầu. |
| `POST /api/v1/admin/equipment/maintenance-tickets/{ticketCode}/wait-for-customer` | Tạm dừng xử lý để chờ thông tin/xác nhận bên liên quan. | `MAINTENANCE_MANAGE`; theo branch. | BR-054 | Ticket không `IN_PROGRESS`. |
| `POST /api/v1/admin/equipment/maintenance-tickets/{ticketCode}/resolve` | Ghi chi phí/cách xử lý, chuyển ticket `RESOLVED` và cập nhật asset tương ứng. | `MAINTENANCE_MANAGE`; theo branch. | BR-052, BR-054 | Ticket chưa được xử lý, resolution thiếu hoặc trạng thái asset race. |
| `POST /api/v1/admin/equipment/maintenance-tickets/{ticketCode}/close` | Đóng ticket đã resolve. | `MAINTENANCE_MANAGE`; theo branch. | BR-054 | Ticket không `RESOLVED` hoặc đã đóng. |
| `GET /api/v1/admin/equipment/maintenance-history` | Tra lịch sử mọi action bảo trì theo branch/asset/ticket. | `MAINTENANCE_VIEW`; theo branch. | BR-052 đến BR-054 | Branch, khoảng thời gian hoặc bộ lọc không hợp lệ. |
