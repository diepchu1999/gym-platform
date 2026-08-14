# Hướng dẫn Frontend

> Bản tiếng Việt (canonical). English: [`../../en/architecture/frontend-guideline.md`](../../en/architecture/frontend-guideline.md).

## Nền tảng kỹ thuật
- React.
- TypeScript.
- Vite cho build/dev server.
- React Router cho route.
- TanStack Query cho server state/cache.
- React Hook Form + Zod (`z.infer`) cho form và contract runtime.
- Material UI + MUI X Data Grid Community cho admin UI/bảng dữ liệu.
- `oidc-client-ts` + `react-oidc-context` cho Authorization Code + PKCE S256.
- Web trước.
- Chưa có app mobile ở giai đoạn đầu.
- Dùng pattern React hiện đại với functional component và hooks.

## Mục tiêu ứng dụng
Mục tiêu web ban đầu:
- Admin web.
- Màn hình vận hành nhân viên/chi nhánh.
- Web hướng member có thể thêm sau khi xong luồng admin lõi.

Admin và member web là **hai SPA độc lập**. P10 đã tách client Keycloak, realm role
và namespace API; một token có cả `STAFF` và `MEMBER` bị từ chối ở cả hai phía.
Không import API client admin vào member web hoặc ngược lại. Xem ADR-0013.

## Cấu trúc khuyến nghị

```text
src/
 ├── app/                 # app bootstrap, router, providers
 ├── shared/              # shared UI, utils, hooks, API client
 ├── features/
 │   ├── member/
 │   ├── kyc/
 │   ├── package/
 │   ├── contract/
 │   ├── payment/
 │   ├── checkin/
 │   ├── booking/
 │   ├── group-class/
 │   ├── pt/
 │   ├── private-room/
 │   ├── inventory/
 │   ├── pantry/
 │   └── equipment/
 └── pages/               # màn hình cấp route nếu dùng page folder
```

## Quy tắc TypeScript
- Không dùng JavaScript thuần cho file nguồn chính.
- Model request/response API phải có kiểu.
- Tránh `any` trừ khi có lý do rõ ràng.
- Dùng type/enum theo miền cho các trạng thái.

## Tích hợp API
- Tách hàm API client khỏi UI component.
- UI component không nên tự dựng URL thô ở khắp nơi.
- Tập trung xử lý auth token.
- Tập trung xử lý lỗi cho business error.
- Parse envelope và `data` bằng Zod tại API module. Không khai lại type bằng tay
  khi có thể suy ra bằng `z.infer`.
- Lỗi `409` giữ nguyên `code` và `message` backend, hiển thị gần thao tác gây lỗi.
- Request bị `401` được silent renew và retry đúng một lần. Không retry `403`,
  `409` hoặc mutation.

## Auth và chi nhánh

- Token/OIDC state nằm trong `sessionStorage`: giảm thời gian tồn tại so với
  `localStorage`, nhưng vẫn chịu rủi ro XSS; CSP và tránh HTML không tin cậy vẫn
  bắt buộc. SPA không nhận mật khẩu.
- Logout gọi OIDC end-session, xoá query cache và state phiên.
- Chi nhánh đang chọn nằm trong query string. Context chỉ phản chiếu URL, không
  tạo nguồn sự thật thứ hai. `localStorage` chỉ nhớ fallback lần mở sau.
- `/api/v1/admin/me` hỗ trợ hiển thị hồ sơ, assignment và permission. Đây không
  phải chốt bảo mật; backend vẫn authorize mọi endpoint.

## Lát cắt admin đầu tiên

`frontend-admin/` phục vụ vòng lặp quầy: đăng nhập -> tìm/tạo member -> KYC ->
bán gói -> ký hợp đồng -> thu tiền tại quầy -> check-in QR. Mọi URL tài nguyên
dùng business code, không dùng PK.

Màn hình scan chỉ hiển thị `memberCode`, `fullName` và loại check-in khi backend
đã resolve được token. QR hết hạn/đã dùng vẫn có thể có danh tính nếu nonce còn
tra được; nonce không tồn tại trả danh tính `null`. Không trả ảnh CCCD/object key.

Lát cắt group class bổ sung vòng lặp: bán class pass không hợp đồng -> xem lịch
tuần -> đặt chỗ -> roster -> điểm danh -> huỷ/hoàn quyền lợi. Lịch desktop dùng 7
cột; tablet dùng segmented control theo ngày nhưng dùng chung dữ liệu/component.
Playwright cho PKCE, logout và smoke loop quầy vẫn là nợ kiểm thử đã ghi trong
`admin-web-development.md`; P14 không âm thầm coi phần này là đã hoàn thành.

## Nền tảng UI/UX
Màn hình admin ưu tiên tốc độ vận hành:
- Tìm member theo phone/CCCD/member code.
- Hỗ trợ check-in nhanh.
- Xem lịch booking dạng calendar.
- Thấy rõ trạng thái thanh toán.
- Filter theo chi nhánh ở mọi nơi liên quan.
- Badge trạng thái rõ ràng.

## Quy tắc tài liệu
Khi chọn thư viện frontend như UI kit, router, query/caching, state management, hay form library, cập nhật file này và tạo ADR nếu quyết định quan trọng.
