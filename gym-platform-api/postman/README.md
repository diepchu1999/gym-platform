# Postman — Check-in E2E

Bộ test tay end-to-end cho module Check-in (P4): phát QR token → scan → các nhánh từ chối → trial 1 lần/ngày.

## File
- `gym-checkin.postman_collection.json` — Postman Collection v2.1 (đã nhúng sẵn biến + script tự lưu `token`/`nonce`/`membershipCode` + assert kết quả).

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
3. Chạy app trên `:8080` (IntelliJ: `com.gym.GymPlatformApiApplication`, hoặc `./mvnw spring-boot:run`). Đợi Flyway apply xong.
4. Import file `.json` vào Postman. Biến nằm ở tab **Variables** của collection (không cần Environment riêng).

Mọi request `POST /api/v1/checkins/qr-tokens` gửi cả `memberCode` và `branchCode`;
token đăng nhập phải có `CHECKIN_SUPPORT` tại chi nhánh đó.

## Thứ tự chạy
1. **0 - Auth → Get token** (tự lưu `{{token}}`; token Keycloak sống ~5 phút, hết hạn thì chạy lại).
2. **1 - Seed (paid path)** — tạo branch, member, paid plan và activate membership;
   membership activation tự nâng member hợp lệ lên `ACTIVE`.
3. **2 - Check-in (paid)** — `Scan` phải `ALLOWED`; kế đó `QR_ALREADY_USED`, `DUPLICATE_SCAN`. Cặp `QR_EXPIRED` cần **đợi >60s** giữa issue và scan (token TTL 60s).
4. **3 - Trial (DB authoritative)** — submit/approve KYC rồi kích hoạt qua endpoint
   `/api/v1/admin/members/{memberCode}/trial`. Sau `Scan trial #1 (ALLOWED)` xoá
   Redis rồi mới chạy 2 request cuối:
   ```bash
   docker exec gym-platform-redis redis-cli FLUSHALL
   ```
   → `Scan trial #2` vẫn ra `TRIAL_DAILY_LIMIT_REACHED` ⇒ chốt nằm ở DB (`ux_trial_daily`), không phải Redis.
5. **4 - Trial bypass defense (KYC_REQUIRED)** — tạo member chưa KYC, cố tình tạo và
   activate membership `TRIAL` trực tiếp qua `/api/v1/admin/memberships`, sau đó
   issue QR rồi scan **hai lần cùng nonce**. Cả hai lần phải là `DENIED` với
   `deniedReason=KYC_REQUIRED`, chứng minh policy deny không consume token và không
   giữ duplicate lock.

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
  Kịch bản bypass phải có dòng `result='DENIED'` và
  `denied_reason='KYC_REQUIRED'`.
