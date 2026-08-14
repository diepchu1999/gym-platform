# Danh mục API theo nghiệp vụ

> Đây là tài liệu tiếng Việt canonical. Bản tiếng Anh chưa được thực hiện và đang là nợ tài liệu có chủ đích.

Danh mục này giúp người hiểu nghiệp vụ trả lời bốn câu hỏi: endpoint làm gì, ai được gọi, dùng lúc nào và khi nào bị từ chối. Đây không phải tài liệu thay thế Postman hoặc mô tả DTO; request/response field vẫn lấy từ code và các collection Postman.

## Phạm vi hiện tại

| Mảng nghiệp vụ | Số endpoint | Tài liệu |
|---|---:|---|
| Lễ tân / tiếp đón | 27 | [01-reception.md](01-reception.md) |
| Đặt lịch và lớp | 95 | [02-booking-and-classes.md](02-booking-and-classes.md) |
| Bán hàng và kho | 42 | [03-sales-and-inventory.md](03-sales-and-inventory.md) |
| CSKH | 30 | [04-customer-care.md](04-customer-care.md) |
| Tiền và phục hồi dịch vụ | 23 | [05-payment-and-recovery.md](05-payment-and-recovery.md) |
| Thiết bị và bảo trì | 15 | [06-equipment-and-maintenance.md](06-equipment-and-maintenance.md) |
| Quản trị hệ thống | 15 | [07-system-administration.md](07-system-administration.md) |
| API dành cho thành viên | 7 | [08-member-api.md](08-member-api.md) |
| Payment callback | 1 | [09-payment-callback.md](09-payment-callback.md) |
| **Tổng** | **255** | |

Mỗi endpoint chỉ xuất hiện trong đúng một file. Một workflow đi qua nhiều mảng dùng liên kết chéo, không chép lại endpoint.

## Cách đọc bảng

- **API**: HTTP method và path thật trong Spring.
- **Làm gì / khi dùng**: ý nghĩa nghiệp vụ và thời điểm thao tác.
- **Quyền và phạm vi**: permission ứng dụng và phạm vi global/chi nhánh. `STAFF` hoặc `MEMBER` nghĩa là endpoint chỉ có cổng realm role, không có permission ứng dụng riêng.
- **BR**: chỉ dẫn tới mã trong [business-rules.md](../business/business-rules.md). Nội dung business rule không được sao chép vào đây.
- **Từ chối thường gặp**: điều kiện tiên quyết và xung đột nghiệp vụ thường gặp, không phải danh sách đầy đủ mọi validation field.

## Lỗi dùng chung

- `400`: request không hợp lệ hoặc thiếu điều kiện đầu vào.
- `401`: thiếu JWT hợp lệ, trừ payment callback.
- `403`: sai namespace (`STAFF`/`MEMBER`), token có đồng thời hai realm role, thiếu permission hoặc vượt phạm vi chi nhánh.
- `404`: business code không tồn tại. API phía thành viên cũng dùng `404` khi tài nguyên không thuộc chính thành viên để không làm lộ sự tồn tại của dữ liệu người khác.
- `409`: trạng thái đã đổi, thao tác lặp, hết quota/tồn kho, trùng lịch hoặc race condition khiến điều kiện guarded update không còn đúng.

## Chống lệch với code

`ApiBusinessCatalogCoverageTests` đọc trực tiếp `RequestMappingHandlerMapping`, tạo khóa `METHOD + PATH`, rồi so hai chiều với cột **API** của chín file này. Build thất bại khi endpoint production chưa được ghi, endpoint đã xóa còn nằm trong tài liệu, một endpoint được ghi nhiều lần, thiếu file hoặc không parse được bất kỳ dòng API nào.

Test bỏ qua controller chỉ phục vụ test như `SecurityProbeController`. Khi báo endpoint thiếu, test đề xuất đúng file nghiệp vụ cần cập nhật.

Giới hạn bắt buộc phải hiểu: test chỉ bảo đảm **độ phủ method/path**. Test không chứng minh mô tả nghiệp vụ, permission, BR hoặc nguyên nhân từ chối là đúng. Mọi thay đổi endpoint vẫn phải đọc service/domain/SQL, cập nhật tài liệu và được review về ngữ nghĩa.

## Quy tắc bảo trì

Mọi epic thêm, sửa hoặc xóa endpoint phải cập nhật file tương ứng trong cùng thay đổi. Không dùng việc test đang xanh làm lý do bỏ qua review nội dung. Không đưa payload chứa dữ liệu thật, secret, token hoặc thông tin KYC vào tài liệu này.

## Phát hiện cần chủ dự án xác nhận

Các điểm dưới đây phản ánh code hiện tại; catalog không tự sửa hành vi:

1. Mười generic booking write endpoint dưới `/api/v1/admin/bookings` không có đường thành công. `BookingType` chỉ gồm `GROUP_CLASS`, `PT`, `PRIVATE_ROOM`, `MASSAGE` và routing policy yêu cầu cả bốn đi qua endpoint vertical. Chủ dự án cần quyết định giữ chúng như cổng chặn rõ ràng hay xóa API mồ côi trong một thay đổi riêng.
2. `POST /api/v1/admin/branches` hiện chỉ được bảo vệ bởi realm role `STAFF`, không có permission ứng dụng như `RBAC_MANAGE` hoặc permission quản trị branch riêng. Code chưa được đổi trong task tài liệu này.
3. Một nhóm endpoint đọc branch, staff, member, membership và package plan cũng chỉ có cổng `STAFF`, không có permission đọc chi tiết ở tầng ứng dụng. Tài liệu ghi đúng hiện trạng; việc siết quyền cần một epic security riêng nếu chủ dự án yêu cầu.
4. BR-038 trong `business-rules.md` nói trạng thái `CLEANING` chặn đặt private room, nhưng `PrivateRoomStatusPolicy.blocksFutureBooking` và `modules/private-room.md` chỉ chặn `MAINTENANCE`/`CLOSED`; `CLEANING` không chặn lịch tương lai. Đây là lệch giữa business rule canonical và code đã được triển khai, cần chủ dự án chốt ở thay đổi riêng.
5. Hai endpoint vận hành outbox dùng `{eventId}` là UUID khóa nội bộ. Đây là ngoại lệ so với quy tắc API dùng business code và không lộ primary key; catalog giữ đúng contract hiện tại, còn việc bổ sung business code hoặc chấp nhận ngoại lệ phải được chốt trong một thay đổi riêng.
