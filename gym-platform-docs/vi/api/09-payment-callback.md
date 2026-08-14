# API payment callback

> 1 endpoint public tại HTTP security boundary. Đây là trust boundary giữa provider và hệ thống, không dùng JWT staff/member.

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `POST /api/v1/payments/callback/{provider}` | Nhận callback thanh toán online, xác minh HMAC trên đúng raw bytes, đối chiếu amount/currency trong DB và kích hoạt đúng vertical khi payment hợp lệ. Callback lặp trả `200` với kết quả cũ, không tạo side effect lần hai. | Public route; bắt buộc HMAC provider, timestamp trong skew và provider được hỗ trợ. | BR-043, BR-046, BR-065 | Chữ ký/timestamp/provider sai, payload thiếu, order/payment không khớp, coupon reservation hết hạn hoặc amount/currency khác dữ liệu server. |

Không ghi secret, raw callback thật hoặc provider transaction thật vào tài liệu. Việc endpoint không yêu cầu JWT không có nghĩa là bỏ xác thực; HMAC và idempotency DB là chốt bảo mật bắt buộc.
