# ADR-0014: Stack Frontend cho Admin Web

> Bản tiếng Việt (canonical). English: [`../../en/decisions/adr-0014-admin-frontend-stack.md`](../../en/decisions/adr-0014-admin-frontend-stack.md).

## Status
Accepted

## Quyết định
Dùng Vite, React Router, TanStack Query, React Hook Form, Zod, Material UI,
MUI X Data Grid Community, `oidc-client-ts` và `react-oidc-context`.

Data Grid Community đáp ứng lát cắt đầu. Chỉ nâng lên Pro khi gặp giới hạn đã đo
được; bản Pro có license thương mại và không được đưa vào dependency mặc định.
Contract API viết tay theo đúng endpoint dùng tới và parse runtime bằng Zod.

## Hệ quả
Stack phổ biến, tài liệu/hệ sinh thái dày, phù hợp admin nhiều bảng/form. Bundle
đầu tiên còn lớn; route-level lazy loading là tối ưu tiếp theo khi số màn hình tăng.
