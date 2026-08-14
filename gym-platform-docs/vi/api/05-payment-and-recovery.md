# API tiền và phục hồi dịch vụ

> 23 endpoint. Xem quy ước chung tại [README.md](README.md). Các endpoint này không thay đổi logic callback/kích hoạt đã được kiểm chứng; phục hồi BR-058 đi qua bước quản lý duyệt rồi kế toán chi tiền ngoài hệ thống.

## Hợp đồng

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/contracts/{contractCode}` | Xem hợp đồng của đơn mua gói chính trước/sau khi ký. | `ORDER_VIEW`; theo sale branch hợp đồng. | BR-042, BR-043 | Contract không tồn tại hoặc vượt phạm vi branch. |
| `POST /api/v1/admin/contracts/{contractCode}/sign` | Ghi nhận khách đã ký; `signed_at` có nghĩa đã ký và đang chờ thanh toán. | `PACKAGE_SELL`; theo sale branch. | BR-042, BR-043 | Hợp đồng đã ký, không còn `PENDING_SIGNATURE` hoặc order tham chiếu không khớp. |

## Payment

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/payments` | Tìm payment theo branch, order, phương thức và trạng thái. | `PAYMENT_VIEW`; theo sale branch. | BR-043, BR-046 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/payments/{paymentCode}` | Xem chi tiết payment và provider reference đã lưu. | `PAYMENT_VIEW`; theo sale branch. | BR-043, BR-046 | Payment không tồn tại hoặc vượt phạm vi branch. |
| `POST /api/v1/admin/orders/{orderCode}/payments/counter` | Ghi nhận tiền mặt/chuyển khoản đã thu tại quầy và kích hoạt đúng vertical trong cùng transaction. | `PAYMENT_RECORD`; theo sale branch. | BR-043, BR-046, BR-065 | Order chưa sẵn sàng, amount/currency lệch, coupon reservation hết hạn, payment lặp hoặc người bán không đủ quyền. |
| `POST /api/v1/admin/orders/{orderCode}/payments/online` | Khởi tạo payment online và trả dữ liệu provider để tiếp tục thanh toán. | `PAYMENT_INITIATE`; theo sale branch. | BR-043, BR-065 | Order không payable, amount/currency sai, coupon hold hết hạn hoặc provider không hỗ trợ. |

## Trả góp

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `POST /api/v1/admin/orders/{orderCode}/installments` | Tạo hồ sơ trả góp `DRAFT` cho đơn gói quý/năm cho phép installment. | `INSTALLMENT_CREATE`; theo sale branch. | BR-044 đến BR-046 | Order/plan không đủ điều kiện, đã có hồ sơ hoặc dữ liệu tài chính không hợp lệ. |
| `POST /api/v1/admin/installments/{applicationCode}/submit` | Nộp hồ sơ `DRAFT -> SUBMITTED`. | `INSTALLMENT_MANAGE`; theo sale branch order. | BR-044 đến BR-046 | Hồ sơ không `DRAFT` hoặc order không còn hợp lệ. |
| `POST /api/v1/admin/installments/{applicationCode}/pending-provider-approval` | Ghi nhận hồ sơ đã gửi nhà tài chính và đang chờ duyệt. | `INSTALLMENT_MANAGE`; theo sale branch. | BR-045, BR-046 | Hồ sơ không `SUBMITTED`. |
| `POST /api/v1/admin/installments/{applicationCode}/approve` | Ghi nhận nhà tài chính đã duyệt nhưng chưa giải ngân. | `INSTALLMENT_MANAGE`; theo sale branch. | BR-045, BR-046 | Hồ sơ không `PENDING_PROVIDER_APPROVAL`. |
| `POST /api/v1/admin/installments/{applicationCode}/reject` | Ghi nhận nhà tài chính từ chối hồ sơ. | `INSTALLMENT_MANAGE`; theo sale branch. | BR-045, BR-046 | Hồ sơ không còn ở trạng thái có thể reject. |
| `POST /api/v1/admin/installments/{applicationCode}/disburse` | Ghi nhận đã giải ngân; chỉ mốc này kích hoạt chuỗi paid package. | `INSTALLMENT_MANAGE`; theo sale branch. | BR-044 đến BR-046 | Hồ sơ chưa `APPROVED`, plan không còn đủ điều kiện hoặc activation guarded thất bại. |

## Đề nghị phục hồi booking đơn lẻ

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/booking-interruptions` | Xem hàng chờ interruption theo branch và approval status. | `BOOKING_REFUND_APPROVE`; theo branch. | BR-056 đến BR-059, BR-066 | Branch/status/phân trang không hợp lệ. |
| `GET /api/v1/admin/booking-interruptions/{interruptionCode}` | Xem lý do, eligibility snapshot và refund liên quan của một interruption đơn lẻ. | `BOOKING_REFUND_APPROVE`; theo branch. | BR-056 đến BR-059, BR-066 | Interruption không tồn tại, thuộc incident nhóm hoặc vượt scope. |
| `POST /api/v1/admin/booking-interruptions/{interruptionCode}/approve` | Duyệt đề nghị đơn lẻ, phục hồi đúng eligibility snapshot và tạo refund `PENDING` nếu có tiền. | `BOOKING_REFUND_APPROVE`; theo branch. | BR-058, BR-066, BR-069 | Đã duyệt/từ chối, thuộc group incident, nguồn tiền thiếu hoặc restoration không thể thực hiện nguyên tử. |
| `POST /api/v1/admin/booking-interruptions/{interruptionCode}/reject` | Từ chối đề nghị đơn lẻ; không phục hồi tiền, buổi hay quota. | `BOOKING_REFUND_APPROVE`; theo branch. | BR-058, BR-066 | Không còn `PENDING_APPROVAL`, thuộc group incident hoặc reason thiếu. |

## Sự cố group class và duyệt theo nhóm

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/class-session-interruptions` | Tìm incident lớp nhóm và số đề nghị con để quản lý xử lý theo nhóm. | `BOOKING_REFUND_APPROVE`; theo branch. | BR-058, BR-066, BR-068 | Branch/status/phân trang không hợp lệ. |
| `GET /api/v1/admin/class-session-interruptions/{incidentCode}` | Xem incident cùng toàn bộ đề nghị của khách đã check-in. | `BOOKING_REFUND_APPROVE`; theo branch. | BR-058, BR-066, BR-068 | Incident không tồn tại hoặc vượt scope. |
| `POST /api/v1/admin/class-session-interruptions/{incidentCode}/approve` | Duyệt nguyên tử toàn bộ child interruption, phục hồi từng khách và tạo refund tương ứng. | `BOOKING_REFUND_APPROVE`; theo branch. | BR-058, BR-066, BR-068 | Incident không pending, một child không phục hồi được hoặc nguồn refund thiếu làm rollback cả nhóm. |
| `POST /api/v1/admin/class-session-interruptions/{incidentCode}/reject` | Từ chối nguyên tử cả incident; không child nào được phục hồi. | `BOOKING_REFUND_APPROVE`; theo branch. | BR-058, BR-066, BR-068 | Incident không pending hoặc một child đã bị xử lý ngoài nhóm. |

## Phiếu hoàn tiền thủ công

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/refunds` | Xem hàng chờ refund thủ công theo branch và trạng thái. | `REFUND_SETTLE`; theo branch. | BR-066 | Branch/status/phân trang không hợp lệ. |
| `GET /api/v1/admin/refunds/{refundCode}` | Xem amount, allocation payment và người duyệt của một refund. | `REFUND_SETTLE`; theo branch. | BR-066 | Refund không tồn tại hoặc vượt scope. |
| `POST /api/v1/admin/refunds/{refundCode}/complete` | Kế toán xác nhận đã chi ngoài hệ thống, ghi chú và chuyển `PENDING -> COMPLETED`. | `REFUND_SETTLE`; theo branch; người chi phải khác người duyệt. | BR-066 | Refund không `PENDING`, cùng người duyệt, amount/allocation sai hoặc thao tác lặp. |

`FAILED` của refund được giữ cho luồng xử lý sau này; epic hiện tại không tự gọi provider refund và không tự chuyển refund sang `FAILED`.
