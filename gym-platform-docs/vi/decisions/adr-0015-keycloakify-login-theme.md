# ADR-0015: Theme đăng nhập Keycloak bằng Keycloakify

> Bản tiếng Việt (canonical). English: [`../../en/decisions/adr-0015-keycloakify-login-theme.md`](../../en/decisions/adr-0015-keycloakify-login-theme.md).

## Status
Accepted

## Quyết định
Dùng Keycloakify + React/TypeScript cho theme `gym-admin`, giữ Authorization Code
+ PKCE. SPA không dựng form mật khẩu. `DefaultPage` của Keycloakify giữ đầy đủ
protocol page (login, verify email, update/reset password, info, error, logout),
trong khi template/style chung mang nhận diện admin.

Theme được chọn theo client bằng attribute `login_theme`; `gym-member-web` không
dùng theme admin. Local mount JAR; UAT dùng custom Keycloak image chạy `kc.sh build`.
Realm chỉ bật locale `vi`. Vì Keycloak 26.1 và Keycloakify không có bundle tiếng
Việt mặc định, theme tự duy trì `messages_vi` cho toàn bộ hành trình nhân viên được bật.

## Hệ quả
UI nhất quán với React stack mà không tái hiện logic credential. Cần build JAR mỗi
khi đổi theme, kiểm đủ message key và kiểm tương thích khi nâng Keycloak/Keycloakify.
