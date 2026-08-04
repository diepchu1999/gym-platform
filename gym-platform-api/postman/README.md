# Postman — Manual E2E Collections

Các bộ test tay end-to-end cho gym-platform.

## File
- `gym-checkin.postman_collection.json` — Postman Collection v2.1 (đã nhúng sẵn biến + script tự lưu `token`/`nonce`/`membershipCode` + assert kết quả).
- `gym-contract-order.postman_collection.json` — P3 Chặng A: seed dữ liệu, tạo
  order + contract, replay/conflict idempotency, đọc/search bằng `ORDER_VIEW`, ký
  guarded và các validation quantity/TRIAL/STUDENT.
- `gym-payment-installment.postman_collection.json` — P3 Chặng B: counter
  payment, online callback HMAC + replay, kiểm không sinh membership thứ hai, và
  installment từ `DRAFT` đến `DISBURSED`.

## Chuẩn bị
1. Hạ tầng (Postgres + Keycloak + Redis):
   ```bash
   docker compose -f infra/docker/docker-compose.yml up -d postgres keycloak redis
   ```
2. Tạo một secret KYC cố định cho môi trường local, ví dụ:
   ```bash
   export KYC_IDENTITY_PEPPER='replace-with-a-long-random-local-secret'
   ```
   IntelliJ: **Run → Edit Configurations → Environment variables**, thêm
   `KYC_IDENTITY_PEPPER=<secret-local>`. App cố ý fail-fast nếu biến này bị thiếu.
   Không log/commit secret và không đổi nó sau khi đã có dữ liệu KYC.
   Khi chạy collection payment, cấp thêm secret provider MOCK và đặt đúng cùng
   giá trị ở collection variable `callbackSecret`:
   ```bash
   export PAYMENT_PROVIDER_MOCK_SECRET='replace-with-the-same-local-secret'
   ```
3. Chạy app trên `:8080` (IntelliJ: `com.gym.GymPlatformApiApplication`, hoặc `./mvnw spring-boot:run`). Đợi Flyway apply xong.
4. Import file `.json` vào Postman. Biến nằm ở tab **Variables** của collection (không cần Environment riêng).

Mọi request `POST /api/v1/checkins/qr-tokens` gửi cả `memberCode` và `branchCode`;
token đăng nhập phải có `CHECKIN_SUPPORT` tại chi nhánh đó.

## Thứ tự chạy Check-in
1. **0 - Auth → Get token** (tự lưu `{{token}}`; token Keycloak sống ~5 phút, hết hạn thì chạy lại).
2. **1 - Seed (paid path)** — tạo branch, member, paid plan, order + contract, ký
   contract rồi ghi nhận counter payment. Chuỗi payment tự tạo/kích hoạt membership
   và nâng member hợp lệ lên `ACTIVE`; không còn gọi API tạo membership trực tiếp.
3. **2 - Check-in (paid)** — `Scan` phải `ALLOWED`; kế đó `QR_ALREADY_USED`, `DUPLICATE_SCAN`. Cặp `QR_EXPIRED` cần **đợi >60s** giữa issue và scan (token TTL 60s).
4. **3 - Trial (DB authoritative)** — submit/approve KYC rồi kích hoạt qua endpoint
   `/api/v1/admin/members/{memberCode}/trial`. Sau `Scan trial #1 (ALLOWED)` xoá
   Redis rồi mới chạy 2 request cuối:
   ```bash
   docker exec gym-platform-redis redis-cli FLUSHALL
   ```
   → `Scan trial #2` vẫn ra `TRIAL_DAILY_LIMIT_REACHED` ⇒ chốt nằm ở DB (`ux_trial_daily`), không phải Redis.
5. **4 - Closed bypass + SQL KYC_REQUIRED fixture** — request đầu xác nhận
   `POST /api/v1/admin/memberships` đã đóng (`404` hoặc `405`, tuỳ handler mapping).
   Sau khi tạo member chưa KYC,
   chạy fixture SQL dưới đây để cố ý tạo trạng thái bất hợp lệ mà không mở API
   test-only, rồi issue QR và scan **hai lần cùng nonce**. Cả hai lần phải là
   `DENIED` với `deniedReason=KYC_REQUIRED`:
   ```sql
   UPDATE member.member_profile
   SET status = 'ACTIVE'
   WHERE code = 'MB-TRIAL-NO-KYC';

   INSERT INTO membership.membership (
       code, member_id, package_plan_id, contract_id, sale_branch_id,
       status, effective_from, effective_to
   )
   SELECT
       'MBS-KYC-FIXTURE', member.id, plan.id, NULL, branch.id,
       'ACTIVE', now(), now() + interval '7 days'
   FROM member.member_profile member
   JOIN membership.package_plan plan ON plan.code = 'PP-TRIAL'
   JOIN branch.branch_branch branch ON branch.code = 'BR-TEST'
   WHERE member.code = 'MB-TRIAL-NO-KYC'
   ON CONFLICT (code) DO UPDATE
   SET status = 'ACTIVE',
       effective_from = EXCLUDED.effective_from,
       effective_to = EXCLUDED.effective_to;
   ```
   Unit test `CheckinAccessPolicyTests` vẫn là lớp kiểm tự động cho
   `KYC_REQUIRED`; fixture chỉ phục vụ smoke test end-to-end.

## Ghi chú
- Mỗi request có **Tests script** assert kết quả — xem tab **Test Results**.
- Chạy được **Collection Runner** cho một lượt, trừ các bước cần thao tác tay:
  `FLUSHALL` và đợi 60s.
- Redis chỉ giữ duplicate-scan lock; PostgreSQL là authority duy nhất cho TTL và
  one-time nonce consume.
- Xem log để đối chiếu:
  ```sql
  SELECT member_id, branch_id, checkin_type, result, denied_reason, checkin_date
  FROM checkin.checkin_log ORDER BY id DESC LIMIT 20;
  ```
  Kịch bản fixture phải có dòng `result='DENIED'` và
  `denied_reason='KYC_REQUIRED'`.

## Chạy Contract + Order
1. Import `gym-contract-order.postman_collection.json`.
2. Chạy folder theo thứ tự `0` → `4`. Collection dùng `superadmin` và tự lưu
   `orderCode`/`contractCode`.
3. Folder seed chỉ dùng cho DB chưa có các code `BR-ORDER-A`, `MB-ORDER-A`,
   `PP-ORDER-*`. Khi chạy lại trên cùng DB, bỏ qua folder seed và giữ nguyên
   `Idempotency-Key` để kiểm replay; đổi key nếu muốn tạo giao dịch mới.
4. `POST /orders/package-purchase` không nhận giá từ client. Header
   `Idempotency-Key` bắt buộc; body chỉ gồm member/branch/plan code và
   `quantity=1`.

## Chạy Payment + Installment
1. Import `gym-payment-installment.postman_collection.json`; đặt
   `callbackSecret` trùng `PAYMENT_PROVIDER_MOCK_SECRET` của app.
2. Chạy folder `0` → `4` trên DB sạch. Folder `3` ký HMAC trên đúng raw body bằng
   pre-request script, gửi callback `PAID` hai lần và so số membership trước/sau
   replay.
3. Folder `4` chứng minh `APPROVED` chưa có `paymentCode`; chỉ request
   `disburse` mới tạo payment `INSTALLMENT/PAID` và kích hoạt package.
4. Các idempotency key và business code seed là cố định để dễ đọc. Muốn chạy lại
   một giao dịch mới trên cùng DB, đổi code seed và toàn bộ key `p3-b-*`.
