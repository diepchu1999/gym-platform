# ADR-0013: Tách Admin Web và Member Web thành hai SPA

> Bản tiếng Việt (canonical). English: [`../../en/decisions/adr-0013-separate-admin-member-spas.md`](../../en/decisions/adr-0013-separate-admin-member-spas.md).

## Status
Accepted

## Bối cảnh
P10 tách client Keycloak, realm role và namespace API: admin dùng `STAFF` +
`/api/v1/admin/**`; member dùng `MEMBER` + `/api/v1/me/**` và `/api/v1/client/**`.
Token có cả hai role bị fail-closed ở cả hai phía.

## Quyết định
Dùng hai SPA độc lập: `frontend-admin/` và member web trong project riêng khi được
triển khai. Mỗi app sở hữu OIDC config, route, API client và bundle riêng.

## Hệ quả
Giảm nguy cơ import nhầm API/contract giữa hai audience và không phải quản lý hai
phiên OIDC trong một bundle. Đánh đổi là lặp một số hạ tầng UI; phần dùng chung chỉ
được tách package khi có nhu cầu thật, không tạo shared frontend sớm.
