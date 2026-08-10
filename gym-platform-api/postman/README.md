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
- `gym-group-class.postman_collection.json` — P6.A2: đặt lớp bằng pass/trial,
  hoàn lượt khi huỷ hợp lệ, roster và ba race bắt buộc.
- `gym-pt-booking.postman_collection.json` — P6.B2: race giữ cùng slot PT và
  race consume lượt cuối của PT pass.
- `gym-private-room.postman_collection.json` — P6.C3: tạo private room, quota
  VIP, phần vượt quota/non-VIP trả phí, callback replay, hoàn quota khi huỷ/hết
  hold và hai race phòng/quota.
- `gym-massage.postman_collection.json` — P6.D3: catalog và lịch massage, quota
  VIP, non-VIP/VIP hết lượt trả phí, callback replay, huỷ/no-show và ba race bắt
  buộc cho phòng, nhân viên, lượt miễn phí.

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

## Booking lifecycle SQL fixture

P5 chưa nối booking với order/payment, vì vậy không có action staff-confirm để
đưa booking tới `CONFIRMED`. Trước khi smoke test các action lifecycle, chạy
fixture local-only:

```bash
docker exec -i gym-platform-postgres \
  psql -U gym -d gym_platform \
  < gym-platform-api/postman/fixtures/booking_lifecycle.sql
```

Fixture chọn một member `ACTIVE` và branch active hiện có, rồi tạo bốn booking:

- `BKG-LIFECYCLE-FIXTURE`: check-in → start → complete.
- `BKG-NOSHOW-FIXTURE`: đã qua deadline 30 phút, dùng để mark no-show.
- `BKG-CANCEL-FIXTURE`: cách giờ bắt đầu 11 tiếng, dùng để kiểm eligibility.
- `BKG-HOLD-FIXTURE`: hold đã hết hạn, dùng để kiểm lazy cleanup/scheduler.

Đây chỉ là fixture smoke test, không phải API nghiệp vụ và không được dùng trong
production. Booking thật chỉ tới `CONFIRMED` qua `booking.api.BookingProvisioning`
sau entitlement hoặc payment hợp lệ.

## Chạy Booking Core P5

1. Import `gym-booking.postman_collection.json`, chạy folder `0` → `5` theo thứ
   tự. Folder seed dành cho DB chưa có `BR-BOOKING`, `MB-BOOK-A`, `MB-BOOK-B`;
   khi chạy lại thì bỏ qua seed hoặc dọn đúng các code test này trước.
   Để folder lazy-cleanup chứng minh đúng request mới thực hiện cleanup thay vì
   scheduler chạy chen vào, khởi động app local với:

   ```bash
   export BOOKING_LIFECYCLE_SCHEDULER_DELAY_MS=600000
   export BOOKING_LIFECYCLE_SCHEDULER_INITIAL_DELAY_MS=600000
   ```
2. Folder `2` kiểm create, detail, search phân trang và calendar. Search/calendar
   luôn truyền `branchCode`; backend gate bằng `BOOKING_VIEW` tại branch đó.
3. Folder `3` dùng `pm.sendRequest` phát đồng thời hai request của hai member
   khác nhau vào cùng resource/khung giờ. Kết quả bắt buộc: đúng một `200`, một
   `409`, message `Booking resource is already reserved for this period`. Hai
   member khác nhau bảo đảm conflict là `ex_resource_overlap`, không phải
   `ex_member_overlap`.
4. Trong folder `4`, sau request `STOP - expire hold with local SQL`, chạy:

   ```bash
   docker exec gym-platform-postgres psql -U gym -d gym_platform -v ON_ERROR_STOP=1 -c "
   UPDATE booking.booking_hold
   SET expires_at = now() - interval '1 second'
   WHERE id = (
       SELECT hold_row.id
       FROM booking.booking_hold hold_row
       JOIN booking.booking booking_row ON booking_row.id = hold_row.booking_id
       JOIN booking.booking_resource_slot slot ON slot.booking_id = booking_row.id
       JOIN branch.branch_branch branch_row ON branch_row.id = booking_row.branch_id
       WHERE branch_row.code = 'BR-BOOKING'
         AND slot.resource_type = 'PRIVATE_ROOM'
         AND slot.resource_id = 991002
         AND booking_row.status = 'PENDING_PAYMENT'
         AND hold_row.status = 'HELD'
       ORDER BY booking_row.created_at DESC
       LIMIT 1
   );"
   ```

   Chỉ tiếp tục khi lệnh trả `UPDATE 1`. Request replacement phải thành công;
   request detail cuối phải thấy booking cũ `EXPIRED`, hold `RELEASED`, và
   resource slot vẫn còn nhưng có `releasedAt`. Đây là fixture local-only để ép
   thời gian; không thêm endpoint test-only vào application.
5. Trước folder `5`, nạp fixture interruption:

   ```bash
   docker exec -i gym-platform-postgres psql -U gym -d gym_platform \
     < postman/fixtures/booking_interruption.sql
   ```

   Fixture tạo các booking `IN_PROGRESS` độc lập cho toàn bộ ma trận BR-057…059.
   Folder kiểm hai lý do `REFUND_PENDING/PENDING_APPROVAL`, trainer không có
   người thay, khách tự dừng, lý do khác, và hai nhánh đổi tài nguyên. Request
   đổi sang trainer `992106` phải trả `409`; request kế tiếp đổi sang `992107`
   phải giữ booking ở `IN_PROGRESS`. Chạy lại fixture trước khi chạy lại folder
   vì `ABORTED` là terminal.

Booking mới phải cách thời điểm hiện tại ít nhất 30 phút theo BR-055. App dùng
`BOOKING_MIN_LEAD_TIME=PT30M` mặc định; Postman đặt lịch xa hơn mốc này.

## Chạy Group Class P6.A

1. Chạy app với callback secret trùng collection:

   ```bash
   export PAYMENT_PROVIDER_MOCK_SECRET=replace-with-the-same-local-secret
   ```

   Đồng thời vẫn phải cung cấp `KYC_IDENTITY_PEPPER` như phần thiết lập chung.
2. Nạp fixture trước **mỗi lần chạy toàn bộ collection**:

   ```bash
   docker exec -i gym-platform-postgres psql -U gym -d gym_platform \
     < gym-platform-api/postman/fixtures/group_class_a2.sql
   ```

   Fixture tạo branch/phòng/HLV, package plan `CLASS_PASS`, member, sáu session,
   hai class pass cho race và một trial đang hiệu lực. Fixture cũng xoá order,
   payment và class pass do lần chạy A3 trước tạo ra.
3. Import `gym-group-class.postman_collection.json`, đặt `callbackSecret` bằng
   đúng `PAYMENT_PROVIDER_MOCK_SECRET`, rồi chạy folder `0` → `4` theo thứ tự.
4. Folder `1` chạy trọn luồng: order `CLASS_PASS` không contract → online
   payment → callback HMAC → callback lặp trả cùng `classPassCode` → đặt lớp →
   huỷ hoàn lượt → đặt lớp khác → điểm danh `ATTENDED`.
5. Folder `2` kiểm cùng member không đặt cùng lớp hai lần và huỷ trước 10 giờ có
   hoàn lượt.
6. Folder `3` gửi đồng thời hai member vào session `capacity=1`: đúng một request
   `200`, request còn lại `409` do atomic `booked_count < capacity`.
7. Folder `4` gửi đồng thời cùng member trial vào hai session **không trùng giờ**:
   đúng một request thắng. Tách giờ bảo đảm lỗi đến từ trial entitlement guard,
   không phải `ex_member_overlap` của booking P5.

Collection phải được chạy trên fixture mới. Chạy lại riêng folder race khi dữ
liệu cũ còn tồn tại sẽ không còn điều kiện ban đầu và kết quả không có ý nghĩa.

## Chạy PT Booking P6.B

1. Chạy app với `PAYMENT_PROVIDER_MOCK_SECRET` trùng biến `callbackSecret` trong
   collection và bảo đảm Flyway đã apply đến V040. Nạp fixture trước **mỗi lần
   chạy toàn bộ collection**:

   ```bash
   docker exec -i gym-platform-postgres psql -U gym -d gym_platform \
     < gym-platform-api/postman/fixtures/pt_booking_b2.sql
   ```

   Fixture giữ bộ race B2 gồm một branch, một hạng, hai PT, ba member và ba pass.
   Với B3, fixture chỉ seed branch/staff/member/package plan rồi dọn dữ liệu lần
   chạy trước; tier, trainer profile, mapping và pass đều được tạo qua API thật.
2. Import `gym-pt-booking.postman_collection.json`, chạy folder `0` đến `5` theo
   thứ tự. Folder `1` tạo hạng runtime, trainer, availability và mapping plan;
   folder `2` bán hai pass qua order/payment, trong đó callback online lặp phải
   trả cùng `ptSessionPassCode` và không tạo pass thứ hai.
3. Folder `3` đặt và hoàn thành một buổi, nâng PT sang hạng mới, rồi kiểm BR-060:
   pass cũ đã có buổi hoàn thành vẫn đặt được chính PT đó; pass cũ chưa có buổi
   hoàn thành bị `400` với message hướng lễ tân mua pass hạng mới hoặc chọn PT
   cùng hạng cũ. Booking grandfather sau đó được huỷ trước 10 giờ và phải hoàn
   đúng một lượt pass.
4. Folder `4` gửi đồng thời hai member, hai pass vào cùng PT/cùng giờ. Đúng một
   request `200`; request còn lại `409` với message của `ex_resource_overlap`.
5. Folder `5` gửi đồng thời cùng member/pass còn đúng một lượt tới hai PT ở hai
   giờ không trùng nhau. Đúng một request thắng; request kia `409` từ atomic
   consume pass, không phải member/resource overlap.

Phải nạp lại fixture trước khi chạy lại collection hoặc riêng các folder race.
Sau một lần chạy, pass, slot, tier mapping và lịch sử hoàn thành đã thay đổi nên
chạy lại trên dữ liệu cũ không còn chứng minh đúng điều kiện ban đầu.

## Chạy Private Room P6.C

1. Nạp fixture trước mỗi lượt chạy đầy đủ:

   ```bash
   cd /Users/diepchu/project/gym-platform
   docker exec -i gym-platform-postgres psql -U gym -d gym_platform \
     < gym-platform-api/postman/fixtures/private_room_c3.sql
   ```

2. Import `gym-private-room.postman_collection.json` và chạy folder `0` đến `7`
   theo thứ tự. Collection tự lưu token, ba mã phòng, booking/order/payment code
   và tự ký HMAC callback MOCK. Biến `callbackSecret` phải trùng
   `PAYMENT_PROVIDER_MOCK_SECRET` của app.
3. Folder `2` xác nhận booking thuần quota đi thẳng `CONFIRMED` và huỷ sớm hoàn
   quota. Folder `3` xác nhận booking mixed tạo order `PRIVATE_ROOM`, callback
   chuyển quota reservation sang used, confirm booking và replay là no-op. Folder
   `4` xác nhận non-VIP trả toàn bộ phí.
4. Ở request **MANUAL** trong folder `5`, chạy:

   ```bash
   docker exec -i gym-platform-postgres psql -U gym -d gym_platform \
     < gym-platform-api/postman/fixtures/private_room_expire_hold.sql
   ```

   Chờ tối đa 35 giây để booking scheduler chuyển booking sang `EXPIRED` và
   private-room scheduler nhả reservation, rồi chạy hai request tiếp. Booking mới
   phải dùng lại đủ 60 phút quota vừa được trả.
5. Folder `6` gửi đồng thời hai member vào cùng phòng/cùng giờ: đúng một request
   `200`, một request `409` với resource-overlap. Folder `7` gửi hai booking 120
   phút của cùng member ở hai phòng/khung giờ không trùng: cả hai `200`, nhưng chỉ
   một quote dùng 60 phút quota; quote còn lại phải tính đủ 120 phút trả phí.
6. Sau callback/cleanup bất thường, khi số dư hiển thị đáng ngờ, và trước khi sửa
   dữ liệu thủ công, chạy truy vấn đối soát. Kết quả khỏe mạnh là zero row:

   ```bash
   docker exec -i gym-platform-postgres psql -U gym -d gym_platform \
     < gym-platform-api/src/main/resources/sql/privateroom/reconcile_quota_reservations.sql
   ```

Các fixture chỉ dùng cho smoke test local; production không có API ép hold hết hạn.

## Chạy Massage P6.D

1. Nạp fixture trước mỗi lượt chạy đầy đủ:

   ```bash
   cd /Users/diepchu/project/gym-platform
   docker exec -i gym-platform-postgres psql -U gym -d gym_platform \
     < gym-platform-api/postman/fixtures/massage_d3.sql
   ```

2. Import `gym-massage.postman_collection.json`, đặt `callbackSecret` trùng
   `PAYMENT_PROVIDER_MOCK_SECRET`, rồi chạy folder `0` đến `5` theo thứ tự.
   Collection tự tính các slot trong tuần kế tiếp theo `Asia/Ho_Chi_Minh`, tạo
   dịch vụ, ba phòng massage và availability cho hai nhân viên qua API thật.
   Khi kiểm no-show bằng fixture ở bước tiếp theo, khởi động app với scheduler
   booking được trì hoãn để scheduler không chạy chen giữa fixture và request:

   ```bash
   export BOOKING_LIFECYCLE_SCHEDULER_DELAY_MS=600000
   export BOOKING_LIFECYCLE_SCHEDULER_INITIAL_DELAY_MS=600000
   ```
3. Folder `2` kiểm VIP còn lượt đi thẳng `CONFIRMED`, huỷ sớm hoàn lượt. Sau
   request tạo no-show candidate, tại bước **STOP** chạy fixture dưới đây rồi mới
   gọi action no-show:

   ```bash
   docker exec -i gym-platform-postgres psql -U gym -d gym_platform \
     < gym-platform-api/postman/fixtures/massage_no_show.sql
   ```

   Kết quả no-show phải giữ `freeQuotaRestored=false`.
4. Folder `3` kiểm VIP đã hết lượt tạo booking `PENDING_PAYMENT`, order
   `MASSAGE` lấy đúng snapshot 300000 VND, callback PAID confirm booking và
   callback lặp là no-op. Tại bước **STOP** trước callback, chạy truy vấn snapshot
   và ghi lại ba giá trị:

   ```bash
   docker exec -i gym-platform-postgres psql -U gym -d gym_platform \
     < gym-platform-api/postman/fixtures/massage_replay_snapshot.sql
   ```

   Chạy lại đúng truy vấn sau callback lặp. `booking_count`,
   `payment_order_links` và `free_used_count` phải không đổi; booking vẫn chỉ có
   một dòng, một order link, và callback không tiêu lượt miễn phí.
5. Folder `4` kiểm member không phải VIP trả toàn bộ giá bằng counter payment và
   không tiêu quota.
6. Folder `5` chạy ba race độc lập:
   - Cùng phòng/cùng giờ nhưng khác nhân viên: đúng một `200`, một `409` với
     `Massage room is already reserved for this period`.
   - Cùng nhân viên/cùng giờ nhưng khác phòng: đúng một `200`, một `409` với
     `Massage staff is already reserved for this period`.
   - Cùng member giành lượt miễn phí cuối ở hai giờ và tài nguyên khác nhau: đúng
     một booking free thành công; request thua nhận `409` chứa `0 free sessions`
     và `300000 VND`, không sinh booking trả phí ngầm.

Phải nạp lại fixture trước khi chạy lại collection hoặc folder race. Các fixture
chỉ dùng cho smoke test local và không tạo endpoint test-only trong application.

## Chạy Inventory Sale P7.C

1. Nạp fixture trước mỗi lượt chạy đầy đủ:

   ```bash
   cd /Users/diepchu/project/gym-platform
   docker exec -i gym-platform-postgres psql -U gym -d gym_platform \
     < gym-platform-api/postman/fixtures/inventory_sale_c.sql
   ```

   Fixture tạo branch/member, bốn sản phẩm và tồn ban đầu. Order/payment vẫn được
   tạo qua API thật; fixture không tạo giao dịch bán hàng.
2. Import `gym-inventory-sale.postman_collection.json`, chạy folder `0` đến `3`
   theo thứ tự. Để request chứng minh online payment bị đóng trả đúng message
   counter-only, app phải có `PAYMENT_PROVIDER_MOCK_SECRET`; không có secret thì
   provider config sẽ fail trước guard order type.
3. Folder `1` kiểm giá và currency do server lấy từ product, POS thanh toán
   `COUNTER_CASH`, pantry thanh toán `COUNTER_CARD`, và online payment bị từ chối.
   Request tạo pantry phải chạy trong `[06:00, 22:00)` theo
   `Asia/Ho_Chi_Minh`; đây là BR-050 chứ không phải giới hạn của Postman.
4. Folder `2` tạo hai order khi sản phẩm vẫn còn đúng một đơn vị, sau đó gửi hai
   counter payment đồng thời. Kết quả bắt buộc là một `200`, một `409`; truy vấn
   cuối phải thấy quantity bằng 0. Payment thua rollback cùng stock, không có tồn
   âm và không có payment PAID không được cấp hàng.
5. Folder `3` bán ba đơn vị sản phẩm theo lô. Trạng thái cuối phải là
   `P7C-NEAREST=0`, `P7C-LATER=2`, `P7C-NO-EXPIRY=1`; aggregate stock bằng 3.

Nạp lại fixture trước khi chạy lại collection hoặc riêng folder race. Fixture
chỉ dùng cho local smoke test và phải hoàn tất với tổng batch của
`SKU-P7C-FEFO` bằng aggregate stock.

## Chạy Equipment & Maintenance P7.D

1. Bảo đảm Flyway đã áp dụng đến V050. Chuẩn bị dữ liệu thật đang tồn tại:
   một branch active, một room thuộc branch đó, một member và một staff active có
   assignment `MAINTENANCE_STAFF` tại branch. Collection không dùng SQL fixture
   vì cần kiểm chính các logical reference qua API của module branch/member/staff.
2. Import `gym-equipment-maintenance.postman_collection.json`, điền bốn biến
   `branchCode`, `roomCode`, `memberCode`, `maintenanceStaffCode`, rồi chạy folder
   `0` đến `2` theo thứ tự.
3. Folder `1` tạo asset `EQA-*`, báo hỏng trực tiếp, sau đó đi đủ vòng đời
   `NEW -> ASSIGNED -> IN_PROGRESS -> WAITING_CUSTOMER -> RESOLVED -> CLOSED`.
   Resolve phải ghi resolution/cost và đưa thiết bị về `ACTIVE` trong cùng
   transaction. Request cuối báo hỏng thay member và xác nhận response có cả
   `reporterCode` của member lẫn `enteredByEmployeeCode` của staff nhập hộ.
4. Folder `2` kiểm search ticket và history theo branch. Một lượt chạy đầy đủ
   phải có history cho tạo asset, báo hỏng, assign, start, wait, resolve, close và
   báo hỏng member; response chỉ chứa business code, không có database ID.
5. Để kiểm guard race thủ công, gửi đồng thời cùng action `assign`, `start` hoặc
   `resolve` hai lần trên một ticket ở đúng trạng thái đầu vào. Đúng một request
   thành công; request còn lại nhận conflict do guarded update, và history chỉ có
   một dòng cho action đó.

Collection tạo dữ liệu nghiệp vụ thật và không tự dọn. Dùng branch/test data
riêng hoặc thay `qrCode` giữa các lượt chạy vì QR đã khai phải duy nhất.
