# API chăm sóc khách hàng

> 30 endpoint. Xem quy ước chung tại [README.md](README.md). CRM không gọi ngược booking; task no-show tự sinh qua outbox relay, còn các endpoint dưới đây phục vụ thao tác thủ công và đọc hàng chờ.

## Lead

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/crm/leads` | Tìm lead theo branch, trạng thái, nguồn và từ khóa. | `CRM_VIEW`; theo branch. | Không có BR riêng. | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/crm/leads/{leadCode}` | Xem chi tiết một khách hàng tiềm năng. | `CRM_VIEW`; theo branch lead. | Không có BR riêng. | Lead không tồn tại hoặc vượt phạm vi branch. |
| `POST /api/v1/admin/crm/leads` | Tạo lead mới để bắt đầu quy trình tư vấn. | `CRM_LEAD_MANAGE`; theo branch. | Không có BR riêng. | Branch inactive, thông tin liên hệ không hợp lệ hoặc dữ liệu trùng theo constraint hiện có. |
| `POST /api/v1/admin/crm/leads/{leadCode}/contact` | Ghi nhận đã liên hệ lead, `NEW -> CONTACTED`. | `CRM_LEAD_MANAGE`; theo branch. | Không có BR riêng. | Lead không còn `NEW` hoặc đã thay đổi đồng thời. |
| `POST /api/v1/admin/crm/leads/{leadCode}/mark-interested` | Ghi nhận lead quan tâm, chuyển sang `INTERESTED`. | `CRM_LEAD_MANAGE`; theo branch. | Không có BR riêng. | Transition hiện tại không cho phép. |
| `POST /api/v1/admin/crm/leads/{leadCode}/mark-visited` | Ghi nhận lead đã tới chi nhánh. | `CRM_LEAD_MANAGE`; theo branch. | Không có BR riêng. | Lead chưa ở bước phù hợp hoặc đã terminal. |
| `POST /api/v1/admin/crm/leads/{leadCode}/mark-trial-registered` | Ghi nhận lead đã đăng ký trial trong funnel CRM. | `CRM_LEAD_MANAGE`; theo branch. | BR-005 đến BR-007 | Lead chưa ở trạng thái phù hợp; endpoint này không tự cấp trial. |
| `POST /api/v1/admin/crm/leads/{leadCode}/convert` | Liên kết lead với member đã tồn tại và kết thúc funnel ở `CONVERTED`. | `CRM_LEAD_MANAGE`; theo branch. | Không có BR riêng. | Member không tồn tại, lead đã convert/lost hoặc chuyển đổi lần hai. |
| `POST /api/v1/admin/crm/leads/{leadCode}/mark-lost` | Kết thúc lead ở `LOST` với lý do. | `CRM_LEAD_MANAGE`; theo branch. | Không có BR riêng. | Lead đã terminal hoặc reason không hợp lệ. |

## Care task

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/crm/care-tasks` | Tìm task chăm sóc theo branch, loại, trạng thái, người phụ trách và hạn xử lý. | `CRM_VIEW`; theo branch. | BR-021 | Bộ lọc/branch không hợp lệ. |
| `GET /api/v1/admin/crm/care-tasks/{taskCode}` | Xem chi tiết một task chăm sóc. | `CRM_VIEW`; theo branch task. | BR-021 | Task không tồn tại hoặc vượt scope. |
| `POST /api/v1/admin/crm/care-tasks` | Tạo task thủ công và gán staff active tại branch. | `CRM_CARE_MANAGE`; theo branch. | BR-021 | Member/assignee không hợp lệ, branch inactive hoặc due time sai. |
| `POST /api/v1/admin/crm/care-tasks/{taskCode}/start` | Nhận xử lý task, `OPEN -> IN_PROGRESS`. | `CRM_CARE_MANAGE`; theo branch. | BR-021 | Task không `OPEN` hoặc assignee không hợp lệ. |
| `POST /api/v1/admin/crm/care-tasks/{taskCode}/complete` | Hoàn tất task chăm sóc. | `CRM_CARE_MANAGE`; theo branch. | BR-021 | Task chưa `IN_PROGRESS` hoặc đã terminal. |
| `POST /api/v1/admin/crm/care-tasks/{taskCode}/cancel` | Hủy task không còn cần xử lý. | `CRM_CARE_MANAGE`; theo branch. | Không có BR riêng. | Task đã `DONE`/`CANCELLED` hoặc transition không hợp lệ. |

## Care note

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/crm/care-notes` | Tìm ghi chú chăm sóc member trong phạm vi branch. | `CRM_VIEW`; theo branch. | Không có BR riêng. | Member/branch hoặc phân trang không hợp lệ. |
| `POST /api/v1/admin/crm/care-notes` | Thêm ghi chú chăm sóc có tác giả cho member. | `CRM_CARE_MANAGE`; theo branch. | Không có BR riêng. | Member không tồn tại, nội dung rỗng hoặc branch inactive. |

## Ticket CSKH

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/crm/tickets` | Tìm ticket theo branch, trạng thái, priority, member và assignee. | `CRM_VIEW`; theo branch. | Không có BR riêng. | Bộ lọc/branch không hợp lệ. |
| `GET /api/v1/admin/crm/tickets/{ticketCode}` | Xem nội dung, trạng thái và resolution một ticket. | `CRM_VIEW`; theo branch ticket. | Không có BR riêng. | Ticket không tồn tại hoặc vượt scope. |
| `POST /api/v1/admin/crm/tickets` | Tạo ticket khiếu nại/yêu cầu cho member. | `CRM_TICKET_CREATE`; theo branch. | Không có BR riêng. | Member/branch không hợp lệ hoặc nội dung thiếu. |
| `POST /api/v1/admin/crm/tickets/{ticketCode}/assign` | Gán ticket cho staff active tại cùng branch. | `CRM_TICKET_MANAGE`; theo branch. | Không có BR riêng. | Assignee không thuộc branch hoặc ticket đã terminal. |
| `POST /api/v1/admin/crm/tickets/{ticketCode}/start` | Bắt đầu xử lý ticket, sang `IN_PROGRESS`. | `CRM_TICKET_MANAGE`; theo branch. | Không có BR riêng. | Ticket chưa được assign hoặc transition sai. |
| `POST /api/v1/admin/crm/tickets/{ticketCode}/wait-for-customer` | Tạm chờ thông tin/phản hồi từ khách. | `CRM_TICKET_MANAGE`; theo branch. | Không có BR riêng. | Ticket không ở `IN_PROGRESS`. |
| `POST /api/v1/admin/crm/tickets/{ticketCode}/resume` | Tiếp tục xử lý ticket đang chờ khách. | `CRM_TICKET_MANAGE`; theo branch. | Không có BR riêng. | Ticket không ở `WAITING_CUSTOMER`. |
| `POST /api/v1/admin/crm/tickets/{ticketCode}/resolve` | Ghi resolution và chuyển ticket sang `RESOLVED`. | `CRM_TICKET_MANAGE`; theo branch. | Không có BR riêng. | Ticket chưa được xử lý hoặc resolution thiếu. |
| `POST /api/v1/admin/crm/tickets/{ticketCode}/close` | Đóng ticket đã resolve; thao tác được audit. | `CRM_TICKET_MANAGE`; theo branch. | Không có BR riêng. | Ticket không `RESOLVED` hoặc đã đóng. |

## Rating PT và notification queue

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/ratings/pt` | Xem điểm và nội dung đánh giá PT nhưng không lấy danh tính tác giả. | `RATING_VIEW`; theo branch snapshot. | BR-035 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/ratings/pt/with-authors` | Xem rating PT kèm danh tính member cho xử lý nội bộ; thao tác đọc được audit. | Cần cả `RATING_VIEW` và `RATING_VIEW_AUTHOR`; theo branch snapshot. | BR-035 | Thiếu một trong hai quyền nhạy cảm, member reference không còn tồn tại hoặc bộ lọc sai. |
| `GET /api/v1/admin/notifications` | Tìm notification bền theo branch, channel và trạng thái. | `NOTIFICATION_VIEW`; theo branch snapshot. | Không có BR riêng. | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/notifications/{notificationCode}` | Xem một notification đang chờ/đã thất bại/đã gửi. | `NOTIFICATION_VIEW`; theo branch snapshot. | Không có BR riêng. | Notification không tồn tại hoặc vượt scope. |
