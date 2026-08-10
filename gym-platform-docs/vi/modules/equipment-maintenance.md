# Module: Equipment + Maintenance

> Bản tiếng Việt (canonical). English: [`../../en/modules/equipment-maintenance.md`](../../en/modules/equipment-maintenance.md).

## Mục đích

Module `equipment` quản lý tài sản thiết bị đơn chiếc, vị trí, báo hỏng, phiếu bảo trì và lịch sử thao tác. Đây là domain độc lập với `inventory`: thiết bị có mã tài sản và vòng đời riêng, không phải hàng tồn kho đếm theo số lượng.

## Tác nhân và quyền

- Receptionist: đọc thiết bị, báo hỏng trực tiếp hoặc nhập hộ member.
- Maintenance Staff: đọc, báo hỏng và xử lý phiếu bảo trì.
- Branch Manager / Operation Manager: quản lý thiết bị và toàn bộ phiếu trong phạm vi được cấp.
- Super Admin: có toàn bộ quyền.
- Member: có thể báo hỏng theo BR-053, nhưng hiện chưa có member token; lễ tân nhập hộ qua admin API.

Quyền:

- `MAINTENANCE_VIEW`: đọc danh mục, phiếu và lịch sử.
- `MAINTENANCE_REPORT`: tạo báo cáo hỏng.
- `MAINTENANCE_MANAGE`: tạo/cập nhật tài sản và thực hiện action vòng đời phiếu.

Mọi quyền đều được kiểm theo chi nhánh sở hữu thiết bị.

## Tài sản thiết bị

Business code có dạng `EQA-000001`, sinh bởi sequence và default của PostgreSQL. API chỉ nhận/trả business code, không lộ PK.

Thiết bị thuộc đúng một chi nhánh. `roomCode` là tuỳ chọn; nếu khai báo thì room phải tồn tại trong chính chi nhánh đó. `area` dùng cho vị trí không được mô hình hoá thành room. `qrCode`, nếu khai, phải duy nhất.

Trạng thái:

- `ACTIVE`
- `NEED_MAINTENANCE`
- `UNDER_MAINTENANCE`
- `BROKEN`
- `RETIRED` (terminal)

Báo hỏng chuyển thiết bị sang `BROKEN`. Bắt đầu xử lý chuyển sang `UNDER_MAINTENANCE`. Khi resolve phiếu, thiết bị phải chuyển trong cùng transaction về `ACTIVE` hoặc `RETIRED`.

## Báo hỏng

Ticket có business code `MTK-000001`.

- Nhân viên báo trực tiếp: `reporter_type=STAFF`, `reported_by` là staff hiện tại.
- Member báo qua lễ tân: `reporter_type=MEMBER`, `reported_by` là member được resolve qua `member.api`; `entered_by_staff_id` là staff đang đăng nhập và nhập hộ.
- Với báo cáo của staff, `entered_by_staff_id` cũng là staff hiện tại.
- Ảnh chỉ nhận object key, không nhận URL public.

Thiết kế hai trường reporter và người nhập giữ đúng người phát hiện sự cố đồng thời vẫn có dấu audit của nhân viên đã đưa dữ liệu vào hệ thống. Không mở endpoint trực tiếp cho member trước khi có member authentication.

## Vòng đời phiếu

Luồng duy nhất:

```text
NEW -> ASSIGNED -> IN_PROGRESS -> WAITING_CUSTOMER -> RESOLVED -> CLOSED
```

Mỗi mốc là một action riêng và dùng guarded update `WHERE status=<expected>`; không có API setter status tổng quát và không nhận `expectedVersion` từ client.

- `ASSIGNED`: assignee phải là staff active có assignment `MAINTENANCE_STAFF` tại đúng chi nhánh.
- `IN_PROGRESS`: đồng thời chuyển thiết bị sang `UNDER_MAINTENANCE`.
- `WAITING_CUSTOMER`: bước xác nhận/kiểm tra sau xử lý, không được bỏ qua.
- `RESOLVED`: bắt buộc có cách xử lý; có thể ghi chi phí; đồng thời chuyển thiết bị về `ACTIVE` hoặc `RETIRED`.
- `CLOSED`: terminal, chỉ đóng phiếu đã resolve.

## Lịch sử và sự kiện

Mọi write action ghi một dòng `maintenance_history` và một outbox event trong cùng transaction với thay đổi nghiệp vụ. Lịch sử lưu asset, ticket nếu có, action, note, cost, staff thực hiện và thời điểm. Không xoá lịch sử.

> TODO P8: mirror các action nhạy cảm sang `audit_log`; giai đoạn hiện tại đã có history nghiệp vụ và transactional outbox nhưng chưa có audit relay riêng.

## API admin

- `POST /api/v1/admin/equipment/assets`
- `PUT /api/v1/admin/equipment/assets/{assetCode}`
- `PATCH /api/v1/admin/equipment/assets/{assetCode}/status`
- `GET /api/v1/admin/equipment/assets/{assetCode}`
- `GET /api/v1/admin/equipment/assets?branchCode=...`
- `POST /api/v1/admin/equipment/assets/{assetCode}/issues/staff`
- `POST /api/v1/admin/equipment/assets/{assetCode}/issues/member`
- `GET /api/v1/admin/equipment/maintenance-tickets/{ticketCode}`
- `GET /api/v1/admin/equipment/maintenance-tickets?branchCode=...`
- `POST /api/v1/admin/equipment/maintenance-tickets/{ticketCode}/assign`
- `POST /api/v1/admin/equipment/maintenance-tickets/{ticketCode}/start`
- `POST /api/v1/admin/equipment/maintenance-tickets/{ticketCode}/wait-for-customer`
- `POST /api/v1/admin/equipment/maintenance-tickets/{ticketCode}/resolve`
- `POST /api/v1/admin/equipment/maintenance-tickets/{ticketCode}/close`
- `GET /api/v1/admin/equipment/maintenance-history?branchCode=...`

Các API search dùng `count(*) OVER()` và phân trang server-side. Việc enrich branch, room, staff và member dùng batch directory API để tránh N+1 và không query chéo schema.

## Tests trọng yếu

- Room không thuộc chi nhánh của tài sản bị từ chối.
- Báo hỏng member lưu đúng cả member reporter và staff nhập hộ.
- Không thể bỏ qua một mốc hoặc xử lý lặp một action vòng đời.
- Resolve cập nhật ticket, trạng thái thiết bị, history và outbox trong cùng transaction.
- Response chỉ dùng business code, không lộ PK.
