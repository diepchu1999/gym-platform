# Module: CRM + Customer Care

> Bản tiếng Việt (canonical). English: [`../../en/modules/crm-customer-care.md`](../../en/modules/crm-customer-care.md).

## Mục đích

Quản lý lead theo phễu bán hàng, công việc chăm sóc, timeline hội viên và ticket
hỗ trợ theo từng chi nhánh. Module chỉ lưu logical reference sang branch, member
và staff; không join hoặc ghi trực tiếp schema của module khác.

## Tác nhân và quyền

| Quyền | Vai trò |
|---|---|
| `CRM_VIEW` | Super Admin, Operation Manager, Branch Manager, Customer Care, Sales, Receptionist, Marketing Staff |
| `CRM_LEAD_MANAGE` | Super Admin, Operation Manager, Branch Manager, Sales, Receptionist, Marketing Staff |
| `CRM_CARE_MANAGE` | Super Admin, Operation Manager, Branch Manager, Customer Care, Receptionist |
| `CRM_TICKET_CREATE` | Super Admin, Operation Manager, Branch Manager, Customer Care, Receptionist |
| `CRM_TICKET_MANAGE` | Super Admin, Operation Manager, Branch Manager, Customer Care |

Mọi thao tác đọc/ghi đều kiểm permission tại `branchCode`. `branch_id` được
snapshot trên lead, care task, care note và ticket để enforce phạm vi mà không
query chéo schema.

## Business code

- Lead: `CRL-000001`.
- Care task: `CCT-000001`.
- Care note: `CCN-000001`.
- Ticket: `CRT-000001`.

API chỉ nhận và trả business code, không expose PK.

## Lead

```text
NEW -> CONTACTED -> INTERESTED -> VISITED -> TRIAL_REGISTERED -> CONVERTED
  \----------- mọi trạng thái chưa kết thúc có thể chuyển sang LOST --------/
CONVERTED, LOST -> terminal
```

Mỗi bước có action riêng và guarded SQL theo trạng thái hiện tại. Chuyển đổi chỉ
được phép từ `TRIAL_REGISTERED`, yêu cầu một `memberCode` đã tồn tại qua
`member.api`, rồi ghi `converted_member_id`. Guard `status='TRIAL_REGISTERED'
AND converted_member_id IS NULL` chặn chuyển đổi hai lần và race. Chuyển đổi
lead được ghi audit trong cùng transaction.

## Care task và note

Task type:

- `TRIAL_FOLLOWUP`
- `NO_SHOW_CALL`
- `RENEWAL`
- `COMPLAINT_FOLLOWUP`
- `WELCOME`

Task tạo tay bắt buộc gắn ít nhất một member hoặc lead, có người phụ trách đang
active tại đúng chi nhánh và có `due_at`.

```text
OPEN -> IN_PROGRESS -> DONE
OPEN/IN_PROGRESS -> CANCELLED
DONE, CANCELLED -> terminal
```

`DONE` bắt buộc có kết quả. Care note thuộc timeline member và tự snapshot staff
đang đăng nhập làm tác giả; client không được truyền author.

P9.2 consume `BookingNoShowRecorded` qua cổng hẹp `crm.api` và tự tạo task
`NO_SHOW_CALL` ở hàng chờ CHƯA GÁN của chi nhánh, với `dueAt=noShowAt` và
snapshot `bookingCode`. CSKH tự nhận hoặc quản lý phân công sau; hệ thống không
tự chế chính sách chọn một nhân viên. Task tạo tay vẫn bắt buộc assignee.

`source_event_id` và booking logical reference có unique constraint nên relay
hoặc event replay không tạo task thứ hai. Module booking chỉ ghi outbox, không
import hoặc gọi trực tiếp CRM.

## Ticket

```text
NEW -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED
IN_PROGRESS -> WAITING_CUSTOMER
WAITING_CUSTOMER -> IN_PROGRESS hoặc RESOLVED
```

Assign chỉ nhận `assigneeEmployeeCode` đang active và được gán tại đúng chi
nhánh. Resolve bắt buộc có nội dung xử lý; close chỉ nhận ticket `RESOLVED` và
được ghi audit trong cùng transaction. Không có API setter status tổng quát.

## API

Base path: `/api/v1/admin/crm`.

- Lead: `POST/GET /leads`, `GET /leads/{code}` và các action `contact`,
  `mark-interested`, `mark-visited`, `mark-trial-registered`, `convert`,
  `mark-lost`.
- Care: `POST/GET /care-tasks`, `GET /care-tasks/{code}`, các action `start`,
  `complete`, `cancel`; `POST/GET /care-notes`.
- Ticket: `POST/GET /tickets`, `GET /tickets/{code}` và các action `assign`,
  `start`, `wait-for-customer`, `resume`, `resolve`, `close`.

Search dùng `count(*) OVER()` và bắt buộc `branchCode`.

## Kiểm thử trọng yếu

- Lead không được bỏ qua bước; `CONVERTED/LOST` là terminal; chuyển đổi hai lần
  bị từ chối.
- Task không thể `OPEN -> DONE`; task đã kết thúc không được mở lại.
- Ticket không thể bỏ qua assign/start và close chỉ từ `RESOLVED`.
- Assignee phải active và có assignment tại đúng branch.
- Task no-show do hệ thống tạo được phép chưa gán; task tạo tay không được bỏ
  assignee, và replay cùng event/booking chỉ tạo một task.
- User không có permission tại branch nhận `403`; search không trả dữ liệu
  branch khác.
- Audit có bản ghi khi chuyển đổi lead và đóng ticket.
