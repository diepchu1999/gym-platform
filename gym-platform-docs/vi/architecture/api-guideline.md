# Hướng dẫn API

> Bản tiếng Việt (canonical). English: [`../../en/architecture/api-guideline.md`](../../en/architecture/api-guideline.md).

## Phong cách
Dùng API RESTful với request/response JSON.

Dùng danh từ số nhiều cho resource:

```text
/members
/packages
/contracts
/payments
/checkins
/bookings
/class-sessions
/trainers
/private-rooms
/products
/equipment
```

## Cấu trúc Response
Response thành công chuẩn hiện tại:

```json
{
  "success": true,
  "data": {},
  "error": null
}
```

Response lỗi chuẩn hiện tại:

```json
{
  "success": false,
  "data": null,
  "error": {
    "code": "BOOKING_SLOT_UNAVAILABLE",
    "message": "Selected slot is no longer available"
  }
}
```

Nếu cần thêm `meta`, `message`, hoặc `details`, phải cập nhật `ApiResponse`/`ApiError` và tài liệu trong cùng thay đổi.

## Phân trang
Dùng cursor pagination cho danh sách lớn khi có thể.

Với danh sách admin nhỏ, offset pagination ban đầu có thể chấp nhận được.

## Idempotency
Dùng idempotency key cho:
- Payment callback.
- Tạo booking từ app.
- Quét QR check-in.
- Tạo order.

## Mã HTTP thường dùng
- 200: thành công.
- 201: đã tạo.
- 204: không có nội dung.
- 400: lỗi validation/input nghiệp vụ.
- 401: chưa xác thực.
- 403: bị cấm.
- 404: không tìm thấy.
- 409: conflict/race condition/xung đột nghiệp vụ.
- 422: JSON hợp lệ nhưng business rule fail.
- 500: lỗi server bất ngờ.

## Ví dụ Endpoint
Các ví dụ dưới đây dùng namespace bảo mật thật và business code. Không đưa primary key
số nội bộ lên URL. Danh mục đầy đủ và ý nghĩa nghiệp vụ của mọi endpoint nằm tại
[`../api/README.md`](../api/README.md).

Member:
- `POST /api/v1/admin/members`
- `GET /api/v1/admin/members/{code}`
- `PATCH /api/v1/admin/members/{code}`

KYC:
- `POST /api/v1/admin/members/{memberCode}/kyc-requests`
- `POST /api/v1/admin/kyc-requests/{requestCode}/approve`
- `POST /api/v1/admin/kyc-requests/{requestCode}/reject`

Booking:
- `POST /api/v1/admin/group-classes/sessions/{sessionCode}/bookings`
- `POST /api/v1/admin/group-classes/bookings/{bookingCode}/cancel-member-request`
- `POST /api/v1/admin/group-classes/bookings/{bookingCode}/attendance`
- `POST /api/v1/admin/group-classes/sessions/{sessionCode}/complete`

Check-in:
- `POST /api/v1/checkins/qr-tokens`
- `POST /api/v1/checkins/scan`

Payment:
- `POST /api/v1/admin/orders/package-purchase`
- `POST /api/v1/admin/orders/{orderCode}/payments/counter`
- `POST /api/v1/payments/callback/{provider}`
