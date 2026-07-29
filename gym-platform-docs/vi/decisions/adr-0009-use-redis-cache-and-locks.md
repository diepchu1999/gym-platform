# ADR-0009: Dùng Redis cho Cache và Lock ngắn hạn

> Bản tiếng Việt (canonical). English: [`../../en/decisions/adr-0009-use-redis-cache-and-locks.md`](../../en/decisions/adr-0009-use-redis-cache-and-locks.md).

## Status
Proposed (Đề xuất)

## Bối cảnh
Check-in QR cần token một lần, sống ngắn (TTL 30–60s), chặn quét trùng trong vài
phút, và hệ thống cần rate limit + cache dữ liệu đọc-nhiều nóng. Nonce từng được
lưu/xóa ở Redis trước PostgreSQL, nhưng Redis miss do eviction/restart có thể từ
chối nhầm token DB còn hợp lệ; thao tác xóa cũng không rollback cùng transaction DB.

## Quyết định
Dùng **Redis** cho phần **ephemeral, nhạy hiệu năng** không mang vai trò source of
truth: **lock chống quét trùng**, **rate limit** và cache tùy chọn. QR token, TTL,
trạng thái dùng-một-lần và atomic consume nằm hoàn toàn ở **PostgreSQL**. Redis
không được tự mình sinh ra `QR_EXPIRED`/`QR_ALREADY_USED`; PostgreSQL là chốt duy
nhất cho nonce. Các bất biến bền vững khác vẫn dùng constraint/atomic SQL/transaction.

## Hệ quả
Tích cực: Redis eviction/restart không đốt hoặc từ chối nhầm QR token hợp lệ; DB
transaction quyết định duy nhất việc consume. Đánh đổi: mỗi issue/scan token đi qua
PostgreSQL; Redis vẫn là hạ tầng cần thiết cho duplicate-scan window/rate limit/cache.

## Quy tắc
- Use case Redis: lock cửa sổ chống quét trùng, rate limit, read cache.
- QR token TTL + nonce một lần thuộc PostgreSQL; consume bằng guarded atomic update.
- Mọi bất biến mang tính đúng-đắn PHẢI có thêm constraint/atomic update ở PostgreSQL.
- Lock ngắn hạn và có giới hạn thời gian (TTL) để tránh deadlock khi crash.
- Duplicate lock phải có owner token; chỉ request sở hữu mới được release.
- Không lưu CCCD hoặc QR nonce trong Redis.
