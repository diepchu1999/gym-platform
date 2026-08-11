# Rating

## Phạm vi P8.B

Module `rating` sở hữu một nguồn sự thật `rating.rating` cho mọi loại đánh giá.
P8.B hiện thực vertical PT trước; các subject CLASS/BRANCH/SERVICE/EQUIPMENT/SUPPORT
giữ chỗ trong schema nhưng chưa mở luồng submit.

## Điều kiện rating PT

- Điểm từ 1 đến 5.
- Booking phải là PT, trạng thái `COMPLETED`, có `completed_by_trainer_at`, thuộc
  đúng member và đúng trainer. Module rating xác nhận qua `pt.api`, không đọc
  schema `pt` hoặc `booking`.
- Mỗi booking PT chỉ được rating một lần; partial unique
  `ux_rating_pt_booking_once` là chốt race.
- Tác giả luôn ẩn với PT. Constraint `ck_rating_pt_author_hidden` và default
  privacy-by-default cùng ép giá trị false.
- Chưa có HTTP submit. Cổng `rating.api.RatingSubmission` chờ epic member
  authentication; staff không được nhập đánh giá hộ member.

## Đọc và quyền

- `GET /api/v1/admin/ratings/pt`: yêu cầu `RATING_VIEW`, trả điểm và nội dung,
  hoàn toàn không gọi `member.api`.
- `GET /api/v1/admin/ratings/pt/with-authors`: yêu cầu thêm
  `RATING_VIEW_AUTHOR`, batch-resolve member qua `member.api` và ghi audit
  `RATING_AUTHORS_VIEWED` trong cùng transaction.
- Mọi truy vấn bắt buộc `branchCode`; `branch_id` được snapshot trên rating để
  enforce scope mà không JOIN chéo schema.
- PT chỉ xem rating của trainer profile chính mình. Class Instructor chưa có
  subject CLASS trong P8.B nên không được dùng endpoint PT. Manager/CSKH được
  xem điểm trong branch; quyền xem tác giả vẫn chỉ thuộc manager đã được grant.

## Smoke test

Vì chưa có member authentication, fixture local tạo một booking PT hoàn thành và
chèn rating trực tiếp. Fixture không phải API nghiệp vụ và không được dùng ở UAT/
production. Đường đọc mặc định phải không có `author`; đường nhạy cảm có author và
sinh audit log.
