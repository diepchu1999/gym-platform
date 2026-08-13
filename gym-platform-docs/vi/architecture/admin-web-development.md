# Admin Web và Keycloak Theme

> Bản tiếng Việt (canonical). English: [`../../en/architecture/admin-web-development.md`](../../en/architecture/admin-web-development.md).

## Chạy local

1. Build theme trước khi start Keycloak:

```bash
cd keycloak-theme-admin
npm ci
npm run build-keycloak-theme
```

2. Start hạ tầng từ root repo:

```bash
export KEYCLOAK_PROVISIONING_CLIENT_SECRET=local-dev-only-change-me
docker compose -f infra/docker/docker-compose.yml up -d postgres keycloak redis
```

Biến trên chỉ dùng local và phải khớp secret mà realm import cấp cho provisioning
client. Không commit secret của môi trường thật vào repo.

3. Chạy backend cổng 8080, sau đó admin web:

```bash
cd frontend-admin
cp .env.example .env.local
npm ci
npm run dev
```

Mở `http://localhost:5173`. Vite proxy `/api` tới `http://localhost:8080`, nên
backend không cần CORS local. Production/UAT phải dùng reverse proxy cùng origin.

## Auth

- Client `gym-admin-web`: Authorization Code + PKCE S256, Direct Access Grant tắt.
- Token lưu trong `sessionStorage`; 401 renew/retry đúng một lần.
- Logout gọi end-session và xoá cache phiên.
- `resetPasswordAllowed=false` được giữ cho tới khi SMTP được cấu hình và test.
  Theme reset/update password đã có sẵn, nên khi bật cờ không rơi về UI mặc định.
- `verifyEmail=false` ở realm chỉ có nghĩa Keycloak không tự ép **mọi** user xác
  thực email. Nó không vô hiệu hoá required action `VERIFY_EMAIL` được backend
  gửi tường minh bằng execute-actions-email cho từng member; hai cấu hình không đá nhau.

### Ngôn ngữ theme

Realm chỉ bật locale `vi` và đặt `defaultLocale=vi`, nên trang đăng nhập không hiện
bộ chuyển ngôn ngữ. Keycloak 26.1 và bộ locale mặc định của Keycloakify 11.15 không
có tiếng Việt; theme phải tự sở hữu bundle này.

[`messages_vi.ts`](../../../keycloak-theme-admin/src/login/messages_vi.ts) là danh
sách đầy đủ 133 key theme đang dịch: 27 action/field chung; 26 login/logout/session;
26 quên mật khẩu, xác thực email và required action; 28 validation mật khẩu/form;
26 info/success/error/page-expired. Các key ngoài hành trình nhân viên này vẫn dùng
fallback của Keycloakify và không được coi là đã Việt hóa. Khi thêm một protocol
page mới, phải thêm key của page đó vào bundle trước khi bật luồng.

## Quy tắc quyền và chi nhánh

`/api/v1/admin/me` resolve duy nhất từ `jwt.sub`, trả profile staff, scope,
assignment và effective permission. Frontend dùng dữ liệu này để chọn chi nhánh và
ẩn thao tác không phù hợp. Đây chỉ là advisory UX; backend vẫn là chốt quyền.

Chi nhánh ở query string. Global staff thấy mọi chi nhánh active; branch-scoped chỉ
thấy assignment; đúng một chi nhánh được tự chọn; unassigned hiển thị trạng thái rõ.

## Scan check-in

Response scan chỉ chứa mã member, họ tên và loại check-in khi nonce resolve được.
Danh tính có thể xuất hiện cho kết quả từ chối nếu token/member đã xác định; nonce
không tồn tại trả `member=null`. Không trả ảnh CCCD, object key hoặc dữ liệu KYC.

## Build và kiểm

```bash
cd frontend-admin
npm run build
npm test
npm run lint

cd ../keycloak-theme-admin
npm run build-keycloak-theme
```

UAT dùng `infra/docker/keycloak/Dockerfile`: build theme trong Node stage, copy JAR
vào Keycloak, chạy `kc.sh build`, rồi start `--optimized`.

Vùng test frontend hiện khóa ba chỗ dễ vỡ: chuẩn hóa lỗi API và retry 401; bốn
trạng thái chọn chi nhánh; luồng bán gói -> ký hợp đồng -> thu tiền quầy bằng
RTL/MSW, cộng với mapping denied reason của check-in. Playwright cho login PKCE,
logout và smoke loop quầy **chưa được làm** trong lát cắt này; đây là khoản nợ test
đã biết, không phải vùng phủ hiện có.
