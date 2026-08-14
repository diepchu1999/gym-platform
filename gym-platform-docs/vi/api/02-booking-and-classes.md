# API đặt lịch và lớp

> 95 endpoint. Xem quy ước chung tại [README.md](README.md). Các vertical group class, PT, private room và massage có một cửa ghi riêng. `BookingType` hiện chỉ có đúng bốn loại này, nên toàn bộ generic booking write hiện là cổng bảo vệ và không có loại booking nào được phép đi qua.

## Booking engine dùng chung

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/bookings` | Tìm booking theo branch, member, loại, trạng thái và khoảng thời gian. | `BOOKING_VIEW`; theo branch. | BR-017 đến BR-024 | Branch không tồn tại, thiếu quyền hoặc bộ lọc không hợp lệ. |
| `GET /api/v1/admin/bookings/calendar` | Lấy lịch booking để hiển thị theo branch/tài nguyên và khoảng thời gian. | `BOOKING_VIEW`; theo branch. | BR-017, BR-018 | Khoảng thời gian hoặc branch không hợp lệ. |
| `GET /api/v1/admin/bookings/{bookingCode}` | Xem chi tiết một booking generic bằng business code. | `BOOKING_VIEW`; theo branch của booking. | BR-017 đến BR-024 | Booking không tồn tại hoặc vượt phạm vi branch. |
| `POST /api/v1/admin/bookings` | Cổng bảo vệ cho tạo booking generic; hiện không có `BookingType` nào được hỗ trợ qua đường này. | `BOOKING_MANAGE`; chỉ được kiểm nếu sau này có type generic. | BR-017, BR-018, BR-055 | Cả bốn type hiện tại đều bị từ chối và được chỉ tới endpoint vertical. |
| `POST /api/v1/admin/bookings/{bookingCode}/check-in` | Cổng bảo vệ check-in generic; hiện mọi booking đều phải dùng endpoint vertical. | `BOOKING_MANAGE`; theo branch nếu có type được hỗ trợ sau này. | BR-021, BR-022, BR-056 | Cả bốn type hiện tại đều bị routing policy từ chối. |
| `POST /api/v1/admin/bookings/{bookingCode}/wait-customer-confirmation` | Cổng bảo vệ bước chờ khách generic; không có luồng thành công với type hiện tại. | `BOOKING_MANAGE`; theo branch nếu được mở sau này. | BR-021 | Cả bốn type hiện tại đều phải dùng lifecycle vertical. |
| `POST /api/v1/admin/bookings/{bookingCode}/mark-no-show` | Cổng bảo vệ no-show generic; không có luồng thành công với type hiện tại. | `BOOKING_MANAGE`; theo branch nếu được mở sau này. | BR-021 đến BR-023 | Cả bốn type hiện tại đều phải dùng endpoint vertical. |
| `POST /api/v1/admin/bookings/{bookingCode}/start` | Cổng bảo vệ start generic; không có luồng thành công với type hiện tại. | `BOOKING_MANAGE`; theo branch nếu được mở sau này. | BR-056 | Cả bốn type hiện tại đều bị routing policy từ chối. |
| `POST /api/v1/admin/bookings/{bookingCode}/complete` | Cổng bảo vệ complete generic; không có luồng thành công với type hiện tại. | `BOOKING_MANAGE`; theo branch nếu được mở sau này. | BR-056 | Cả bốn type hiện tại đều phải dùng endpoint vertical. |
| `POST /api/v1/admin/bookings/{bookingCode}/cancel-member-request` | Cổng bảo vệ member-cancel generic; không có luồng thành công với type hiện tại. | `BOOKING_MANAGE`; theo branch nếu được mở sau này. | BR-019, BR-020 | Cả bốn type hiện tại đều phải dùng endpoint hủy của vertical. |
| `POST /api/v1/admin/bookings/{bookingCode}/cancel-by-gym` | Cổng bảo vệ gym-cancel generic; không có luồng thành công với type hiện tại. | `BOOKING_CANCEL_GYM`; theo branch nếu được mở sau này. | BR-024 | Cả bốn type hiện tại đều phải dùng endpoint hủy của vertical. |
| `POST /api/v1/admin/bookings/{bookingCode}/reassign-resource` | Cổng bảo vệ đổi tài nguyên generic; không có luồng thành công với type hiện tại. | `BOOKING_MANAGE`; theo branch nếu được mở sau này. | BR-017, BR-059 | Cả bốn type hiện tại đều phải dùng action riêng của vertical. |
| `POST /api/v1/admin/bookings/{bookingCode}/interrupt` | Cổng bảo vệ interruption generic; không có luồng thành công với type hiện tại. | `BOOKING_MANAGE`; theo branch nếu được mở sau này. | BR-056 đến BR-059 | Cả bốn type hiện tại đều phải dùng endpoint interruption của vertical. |

## Group class

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/group-classes/types` | Tìm danh mục loại lớp như Yoga hoặc Kickboxing. | `CLASS_VIEW`; theo branch dùng để scope quyền xem. | BR-025, BR-027 | Branch/bộ lọc không hợp lệ hoặc thiếu quyền. |
| `GET /api/v1/admin/group-classes/types/{typeCode}` | Xem chi tiết một loại lớp. | `CLASS_VIEW`; theo branch request. | BR-025, BR-027 | Loại lớp không tồn tại hoặc thiếu quyền branch. |
| `POST /api/v1/admin/group-classes/types` | Tạo loại lớp mới sau khi xác nhận quyền quản lý lịch tại branch. | `CLASS_SCHEDULE_MANAGE`; theo branch request. | BR-025, BR-027 | Branch không hoạt động hoặc tên loại lớp trùng. |
| `GET /api/v1/admin/group-classes/sessions` | Tìm các buổi lớp theo branch, loại, trạng thái và thời gian. | `CLASS_VIEW`; theo branch. | BR-027 đến BR-029 | Branch hoặc khoảng thời gian không hợp lệ. |
| `GET /api/v1/admin/group-classes/sessions/{sessionCode}` | Xem lịch, phòng, HLV, sức chứa và trạng thái buổi lớp. | `CLASS_VIEW`; theo branch của session. | BR-027 đến BR-029 | Session không tồn tại hoặc vượt phạm vi branch. |
| `POST /api/v1/admin/group-classes/sessions` | Xếp một buổi lớp với loại lớp, phòng, HLV, thời gian và sức chứa. | `CLASS_SCHEDULE_MANAGE`; theo branch. | BR-027 đến BR-029, BR-055 | Phòng sai loại/không dùng được, sức chứa vượt phòng, HLV không hợp lệ hoặc trùng phòng/HLV. |
| `POST /api/v1/admin/group-classes/sessions/{sessionCode}/open` | Mở session đã xếp để nhận booking. | `CLASS_SCHEDULE_MANAGE`; theo branch. | BR-027 | Session không ở `SCHEDULED` hoặc đã được chuyển trạng thái. |
| `POST /api/v1/admin/group-classes/sessions/{sessionCode}/start` | Bắt đầu buổi lớp. | `CLASS_SCHEDULE_MANAGE`; theo branch. | BR-027, BR-056 | Session không ở trạng thái mở/đầy cho phép bắt đầu. |
| `POST /api/v1/admin/group-classes/sessions/{sessionCode}/complete` | Hoàn tất lớp và cascade booking `CHECKED_IN` sang `COMPLETED`; booking chưa đến để scheduler no-show xử lý. | `CLASS_SCHEDULE_MANAGE`; theo branch. | BR-021, BR-022, BR-027 | Session chưa `ONGOING` hoặc batch completion bị race; replay chỉ dọn dữ liệu `CHECKED_IN` cũ. |
| `POST /api/v1/admin/group-classes/sessions/{sessionCode}/cancel` | Hủy cả session và xử lý các booking qua luồng group class. | `CLASS_SCHEDULE_MANAGE`; theo branch. | BR-024 | Session đã bắt đầu/kết thúc hoặc không thể hủy toàn bộ booking nguyên tử. |
| `POST /api/v1/admin/group-classes/sessions/{sessionCode}/interrupt` | Ghi nhận một sự cố giữa buổi ở cấp lớp và sinh đề nghị cho từng khách đã check-in. | `CLASS_SESSION_INTERRUPT`; theo branch. | BR-056 đến BR-058, BR-068 | Session chưa `ONGOING`, đã có incident hoặc không tạo được toàn bộ child interruption nguyên tử. |
| `GET /api/v1/admin/group-classes/sessions/{sessionCode}/bookings` | Xem roster của session bằng batch booking lookup, không tạo N+1. | `CLASS_VIEW`; theo branch session. | BR-026 đến BR-028 | Session không tồn tại hoặc thiếu quyền branch. |
| `POST /api/v1/admin/group-classes/sessions/{sessionCode}/bookings` | Đặt chỗ cho member bằng class pass hoặc entitlement trial được chọn rõ ràng. | `BOOKING_MANAGE`; theo branch session. | BR-010, BR-017, BR-018, BR-026, BR-028 | Lớp đầy, member đã đặt/trùng lịch, pass hết lượt/sai loại hoặc entitlement trial đã dùng. |
| `POST /api/v1/admin/group-classes/bookings/{bookingCode}/attendance` | Đánh dấu `CHECK_IN` hoặc `NO_SHOW` cho một khách; giảng viên chỉ thao tác lớp của mình. | `CLASS_ATTENDANCE_MANAGE`; theo branch và ownership khi quyền chỉ đến từ `CLASS_INSTRUCTOR`. | BR-021 đến BR-023 | Booking không thuộc group class, sai session/ownership, no-show quá sớm hoặc trạng thái không phù hợp. |
| `POST /api/v1/admin/group-classes/bookings/{bookingCode}/cancel-member-request` | Hủy booking lớp theo yêu cầu khách và hoàn lượt nếu đủ mốc 10 giờ. | `BOOKING_MANAGE`; theo branch session. | BR-019, BR-020 | Booking đã check-in/terminal, hủy muộn không được restore hoặc race đã hủy trước. |
| `POST /api/v1/admin/group-classes/bookings/{bookingCode}/cancel-by-gym` | Gym hủy một booking lớp và phục hồi entitlement theo policy. | `BOOKING_CANCEL_GYM`; theo branch. | BR-024 | Booking không còn trạng thái hủy được hoặc entitlement đã được phục hồi. |

## PT: hạng, hồ sơ và lịch làm việc

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/pt/tiers` | Tìm catalog hạng PT dùng cho giá gói và phạm vi pass. | `PT_TIER_MANAGE`; global. | BR-034, BR-060 | Bộ lọc không hợp lệ hoặc thiếu quyền global. |
| `POST /api/v1/admin/pt/tiers` | Tạo một hạng PT cấu hình được lúc chạy. | `PT_TIER_MANAGE`; global. | BR-034 | Tên hạng trùng hoặc dữ liệu hạng không hợp lệ. |
| `PUT /api/v1/admin/pt/tiers/{tierCode}` | Sửa tên, trạng thái và thứ tự hạng PT. | `PT_TIER_MANAGE`; global. | BR-060 | Hạng không tồn tại, tên trùng hoặc cập nhật đồng thời. |
| `GET /api/v1/admin/pt/package-plans/{packagePlanCode}/tier` | Xem hạng PT đang map với một package plan `PT_SESSION`. | `PT_TIER_MANAGE`; global. | BR-034, BR-060 | Plan sai loại/chưa map hoặc hạng không tồn tại. |
| `PUT /api/v1/admin/pt/package-plans/{packagePlanCode}/tier` | Gán plan PT vào một hạng; pass bán sau đó snapshot hạng mới. | `PT_TIER_MANAGE`; global. | BR-034, BR-060 | Plan không phải `PT_SESSION`, hạng không active hoặc mapping race. |
| `GET /api/v1/admin/pt/trainers` | Tìm PT theo branch, trạng thái và hạng. | `PT_VIEW`; theo branch. | BR-030, BR-032 | Branch/bộ lọc không hợp lệ hoặc thiếu quyền. |
| `GET /api/v1/admin/pt/trainers/{trainerCode}` | Xem hồ sơ PT, hạng và branch phụ trách. | `PT_VIEW`; theo branch của PT. | BR-030, BR-032 | PT không tồn tại hoặc vượt phạm vi branch. |
| `POST /api/v1/admin/pt/trainers` | Tạo hồ sơ PT từ staff active có role/assignment phù hợp và hạng bắt buộc. | `PT_PROFILE_MANAGE`; theo branch. | BR-030 | Staff không active/không phải PT tại branch, đã có profile hoặc tier không hợp lệ. |
| `PUT /api/v1/admin/pt/trainers/{trainerCode}` | Cập nhật hồ sơ, trạng thái và hạng của PT. | `PT_PROFILE_MANAGE`; theo branch. | BR-060 | PT/tier không tồn tại, dữ liệu đồng thời thay đổi hoặc assignment không hợp lệ. |
| `GET /api/v1/admin/pt/trainers/{trainerCode}/availability` | Xem các khoảng PT sẵn sàng theo giờ địa phương. | `PT_VIEW`; theo branch PT. | BR-032, BR-033 | PT không tồn tại hoặc thiếu quyền branch. |
| `PUT /api/v1/admin/pt/trainers/{trainerCode}/availability` | Thay toàn bộ lịch availability của PT do quản lý cấu hình. | `PT_SCHEDULE_MANAGE`; theo branch PT. | BR-032, BR-033 | Khoảng giờ trùng/sai 06:00-22:00 hoặc PT không active. |
| `GET /api/v1/admin/pt/me` | PT xem hồ sơ của chính mình. | `PT_MANAGE_OWN`; theo identity/ownership của PT. | BR-030 | Tài khoản staff chưa gắn trainer profile active. |
| `GET /api/v1/admin/pt/me/availability` | PT xem lịch availability của chính mình. | `PT_MANAGE_OWN`; theo ownership. | BR-032, BR-033 | Không resolve được trainer profile của người đăng nhập. |
| `PUT /api/v1/admin/pt/me/availability` | PT tự thay lịch availability của mình. | `PT_MANAGE_OWN`; theo ownership. | BR-032, BR-033 | Khoảng giờ trùng/sai khung hoặc profile không active. |

## PT booking

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `POST /api/v1/admin/pt/bookings` | Đặt buổi PT 90 phút bằng pass đúng hạng hoặc quyền grandfather BR-060. | `BOOKING_MANAGE`; theo branch. | BR-017, BR-018, BR-030 đến BR-034, BR-055, BR-060 | PT không available, trùng lịch, pass hết lượt/sai hạng và không được grandfather. |
| `POST /api/v1/admin/pt/bookings/{bookingCode}/check-in` | Ghi nhận khách đến buổi PT. | `BOOKING_MANAGE`; theo branch. | BR-021, BR-022 | Booking không `CONFIRMED` hoặc quá deadline. |
| `POST /api/v1/admin/pt/bookings/{bookingCode}/start` | Bắt đầu buổi PT sau check-in. | `BOOKING_MANAGE`; theo branch. | BR-056 | Booking chưa check-in hoặc trạng thái đã đổi. |
| `POST /api/v1/admin/pt/bookings/{bookingCode}/complete` | Quản lý/lễ tân hoàn tất buổi PT và ghi dấu completed cho BR-060. | `BOOKING_MANAGE`; theo branch. | BR-060 | Booking chưa `IN_PROGRESS` hoặc đã hoàn tất. |
| `POST /api/v1/admin/pt/me/bookings/{bookingCode}/start` | PT bắt đầu buổi do chính mình phụ trách. | `PT_MANAGE_OWN`; ownership theo trainer. | BR-056 | Booking thuộc PT khác hoặc chưa check-in. |
| `POST /api/v1/admin/pt/me/bookings/{bookingCode}/complete` | PT hoàn tất buổi của chính mình. | `PT_MANAGE_OWN`; ownership theo trainer. | BR-060 | Booking thuộc PT khác hoặc chưa bắt đầu. |
| `POST /api/v1/admin/pt/bookings/{bookingCode}/no-show` | Đánh dấu khách không đến sau deadline. | `BOOKING_MANAGE`; theo branch. | BR-021 đến BR-023 | Chưa tới deadline hoặc booking không ở trạng thái chờ khách. |
| `POST /api/v1/admin/pt/bookings/{bookingCode}/cancel-member-request` | Hủy theo yêu cầu member và phục hồi buổi nếu đủ điều kiện. | `BOOKING_MANAGE`; theo branch. | BR-019, BR-020 | Booking đã bắt đầu/terminal hoặc pass đã được restore. |
| `POST /api/v1/admin/pt/bookings/{bookingCode}/cancel-by-gym` | Gym hủy buổi PT và ghi nhận quyền phục hồi. | `BOOKING_CANCEL_GYM`; theo branch. | BR-024 | Booking không còn hủy được hoặc race restoration. |
| `POST /api/v1/admin/pt/bookings/{bookingCode}/reassign-trainer` | Đổi PT, kể cả giữa buổi theo BR-059, với kiểm tier/grandfather và overlap. | `BOOKING_MANAGE`; theo branch. | BR-017, BR-059, BR-060 | PT mới bận/sai branch/sai tier và không grandfather hoặc booking không phù hợp. |
| `POST /api/v1/admin/pt/bookings/{bookingCode}/interrupt` | Ghi nhận buổi PT đang diễn ra bị gián đoạn và thử đổi PT hoặc tạo recovery. | `BOOKING_MANAGE`; theo branch. | BR-056 đến BR-059 | Chưa check-in, reason/alternative trainer không hợp lệ hoặc interruption đã tồn tại. |

## Private room và booking

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/private-rooms` | Tìm private room theo branch và trạng thái. | `PRIVATE_ROOM_VIEW`; theo branch. | BR-036 đến BR-038 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/private-rooms/{privateRoomCode}` | Xem cấu hình, giá và trạng thái một private room. | `PRIVATE_ROOM_VIEW`; theo branch phòng. | BR-036 đến BR-038 | Phòng không tồn tại hoặc vượt phạm vi branch. |
| `GET /api/v1/admin/private-rooms/{privateRoomCode}/calendar` | Xem lịch đã chiếm của private room trong khoảng thời gian. | `PRIVATE_ROOM_VIEW`; theo branch. | BR-017, BR-036 đến BR-038 | Khoảng thời gian hoặc room code không hợp lệ. |
| `POST /api/v1/admin/private-rooms` | Khai báo private room gắn duy nhất với phòng vật lý. | `PRIVATE_ROOM_MANAGE`; theo branch. | BR-036, BR-037 | Phòng vật lý sai branch/loại, đã được khai báo hoặc giá/currency không hợp lệ. |
| `PUT /api/v1/admin/private-rooms/{privateRoomCode}` | Cập nhật tên, giá và cấu hình private room. | `PRIVATE_ROOM_MANAGE`; theo branch. | BR-036, BR-037 | Phòng không tồn tại, currency/giá không hợp lệ hoặc cập nhật đồng thời. |
| `POST /api/v1/admin/private-rooms/{privateRoomCode}/maintenance` | Đưa phòng vào bảo trì để chặn booking tương lai. | `PRIVATE_ROOM_MANAGE`; theo branch. | BR-037, BR-038 | Transition trạng thái không hợp lệ. |
| `POST /api/v1/admin/private-rooms/{privateRoomCode}/close` | Đóng phòng vận hành. | `PRIVATE_ROOM_MANAGE`; theo branch. | BR-037, BR-038 | Trạng thái hiện tại không cho đóng. |
| `POST /api/v1/admin/private-rooms/{privateRoomCode}/reopen` | Mở lại phòng từ maintenance/closed về available. | `PRIVATE_ROOM_MANAGE`; theo branch. | BR-037, BR-038 | Transition không hợp lệ. |
| `POST /api/v1/admin/private-rooms/{privateRoomCode}/cleaning-complete` | Xác nhận dọn phòng xong và trả phòng về available. | `PRIVATE_ROOM_CLEANING_COMPLETE`; theo branch. | BR-037, BR-038 | Phòng không ở `CLEANING`. |
| `POST /api/v1/admin/private-rooms/bookings` | Đặt private room; dùng quota VIP, giữ quota kèm phần trả thêm hoặc tính phí toàn phần. | `BOOKING_MANAGE`; theo branch. | BR-012 đến BR-014, BR-017, BR-018, BR-055, BR-061, BR-062 | Quá 2 giờ, phòng bận/bảo trì, quota race hoặc giá/currency không nhất quán. |
| `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/check-in` | Check-in private room và đưa phòng vật lý sang `IN_USE`. | `BOOKING_MANAGE`; theo branch. | BR-021, BR-022 | Booking chưa confirmed, phòng không available hoặc quá deadline. |
| `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/start` | Bắt đầu sử dụng private room. | `BOOKING_MANAGE`; theo branch. | BR-056 | Booking chưa check-in. |
| `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/complete` | Hoàn tất sử dụng và đưa phòng sang cleaning. | `BOOKING_MANAGE`; theo branch. | BR-037 | Booking chưa in-progress hoặc room state không khớp. |
| `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/no-show` | Đánh dấu không đến; quota/tiền không được phục hồi. | `BOOKING_MANAGE`; theo branch. | BR-021 đến BR-023 | Chưa tới deadline hoặc trạng thái không phù hợp. |
| `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/cancel-member-request` | Hủy theo yêu cầu member và phục hồi quota nếu đủ mốc. | `BOOKING_MANAGE`; theo branch. | BR-019, BR-020 | Đã bắt đầu/terminal hoặc quota đã restore. |
| `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/cancel-by-gym` | Gym hủy và ghi nhận restoration. | `BOOKING_CANCEL_GYM`; theo branch. | BR-024 | Booking không còn hủy được hoặc restoration đã claim. |
| `POST /api/v1/admin/private-rooms/bookings/{bookingCode}/interrupt` | Ghi nhận gián đoạn giữa buổi; recovery chỉ thực thi sau duyệt khi policy yêu cầu. | `BOOKING_MANAGE`; theo branch. | BR-056 đến BR-058, BR-066 | Chưa check-in, interruption trùng hoặc lý do không hợp lệ. |

## Massage: dịch vụ, phòng và lịch nhân viên

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `GET /api/v1/admin/massage/services` | Tìm danh mục dịch vụ massage, giá và thời lượng. | `MASSAGE_VIEW`; theo branch request. | BR-040, BR-063 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/massage/services/{serviceCode}` | Xem chi tiết một dịch vụ massage. | `MASSAGE_VIEW`; theo branch request. | BR-040, BR-063 | Dịch vụ không tồn tại hoặc thiếu quyền branch. |
| `POST /api/v1/admin/massage/services` | Tạo dịch vụ massage với giá, currency và thời lượng cấu hình. | `MASSAGE_SERVICE_MANAGE`; global. | BR-040 | Code/name trùng hoặc giá/thời lượng không hợp lệ. |
| `PUT /api/v1/admin/massage/services/{serviceCode}` | Cập nhật dịch vụ massage; booking cũ giữ snapshot. | `MASSAGE_SERVICE_MANAGE`; global. | BR-040 | Dịch vụ không tồn tại, dữ liệu không hợp lệ hoặc race. |
| `GET /api/v1/admin/massage/rooms` | Tìm phòng massage theo branch/trạng thái. | `MASSAGE_VIEW`; theo branch. | BR-041 | Branch/bộ lọc không hợp lệ. |
| `GET /api/v1/admin/massage/rooms/{roomCode}` | Xem cấu hình một phòng massage. | `MASSAGE_VIEW`; theo branch phòng. | BR-041 | Room code không tồn tại hoặc vượt scope. |
| `POST /api/v1/admin/massage/rooms` | Khai báo phòng massage gắn với phòng vật lý `MASSAGE_ROOM`. | `MASSAGE_SCHEDULE_MANAGE`; theo branch. | BR-041 | Phòng vật lý sai loại/branch, không available hoặc đã được dùng. |
| `PUT /api/v1/admin/massage/rooms/{roomCode}` | Cập nhật cấu hình phòng massage. | `MASSAGE_SCHEDULE_MANAGE`; theo branch. | BR-041 | Phòng không tồn tại hoặc cập nhật đồng thời. |
| `POST /api/v1/admin/massage/rooms/{roomCode}/maintenance` | Đưa phòng massage vào bảo trì. | `MASSAGE_SCHEDULE_MANAGE`; theo branch. | BR-041 | Transition trạng thái không hợp lệ. |
| `POST /api/v1/admin/massage/rooms/{roomCode}/close` | Đóng phòng massage. | `MASSAGE_SCHEDULE_MANAGE`; theo branch. | BR-041 | Trạng thái hiện tại không cho đóng. |
| `POST /api/v1/admin/massage/rooms/{roomCode}/reopen` | Mở lại phòng massage. | `MASSAGE_SCHEDULE_MANAGE`; theo branch. | BR-041 | Transition không hợp lệ. |
| `POST /api/v1/admin/massage/rooms/{roomCode}/cleaning-complete` | Xác nhận dọn xong và trả phòng về available. | `MASSAGE_SCHEDULE_MANAGE`; theo branch. | BR-041 | Phòng không ở `CLEANING`. |
| `GET /api/v1/admin/massage/rooms/{roomCode}/calendar` | Xem lịch chiếm phòng massage. | `MASSAGE_VIEW`; theo branch. | BR-017, BR-041 | Room/khoảng thời gian không hợp lệ. |
| `GET /api/v1/admin/massage/staff/{employeeCode}/availability` | Xem availability của nhân viên massage. | `MASSAGE_VIEW`; theo branch assignment. | BR-041 | Staff không phải nhân viên massage active tại branch. |
| `PUT /api/v1/admin/massage/staff/{employeeCode}/availability` | Thay toàn bộ availability của nhân viên massage. | `MASSAGE_SCHEDULE_MANAGE`; theo branch assignment. | BR-041 | Khoảng giờ trùng hoặc staff/assignment không hợp lệ. |
| `GET /api/v1/admin/massage/staff/{employeeCode}/calendar` | Xem lịch booking của nhân viên massage. | `MASSAGE_VIEW`; theo branch. | BR-017, BR-041 | Staff không hợp lệ hoặc khoảng thời gian sai. |

## Massage booking

| API | Làm gì / khi dùng | Quyền và phạm vi | BR | Từ chối thường gặp |
|---|---|---|---|---|
| `POST /api/v1/admin/massage/bookings` | Đặt đồng thời phòng và nhân viên; dùng recovery credit trước quota tuần, hoặc đi trả phí. | `BOOKING_MANAGE`; theo branch. | BR-015 đến BR-018, BR-039 đến BR-041, BR-055, BR-063, BR-069 | Trùng phòng/nhân viên/member, hết lượt free, credit/quota race hoặc dịch vụ không active. |
| `POST /api/v1/admin/massage/bookings/{bookingCode}/check-in` | Check-in khách; nhân viên massage chỉ thao tác booking của mình khi quyền chỉ đến từ role đó. | `MASSAGE_ATTENDANCE_MANAGE`; theo branch và ownership có điều kiện. | BR-021, BR-022 | Booking chưa confirmed, quá deadline hoặc ownership không đúng. |
| `POST /api/v1/admin/massage/bookings/{bookingCode}/start` | Bắt đầu buổi massage. | `MASSAGE_ATTENDANCE_MANAGE`; theo branch/ownership. | BR-056 | Chưa check-in hoặc booking thuộc nhân viên khác. |
| `POST /api/v1/admin/massage/bookings/{bookingCode}/complete` | Hoàn tất buổi và giải phóng hai slot, đưa phòng sang cleaning. | `MASSAGE_ATTENDANCE_MANAGE`; theo branch/ownership. | BR-041 | Booking chưa in-progress hoặc room state không khớp. |
| `POST /api/v1/admin/massage/bookings/{bookingCode}/no-show` | Đánh dấu khách không đến; lượt free đã dùng không được trả. | `MASSAGE_ATTENDANCE_MANAGE`; theo branch/ownership. | BR-021 đến BR-023 | Chưa tới deadline hoặc trạng thái không phù hợp. |
| `POST /api/v1/admin/massage/bookings/{bookingCode}/cancel-member-request` | Hủy theo yêu cầu khách và trả lượt free nếu đủ mốc 10 giờ. | `BOOKING_MANAGE`; theo branch. | BR-019, BR-020 | Đã check-in/terminal hoặc lượt đã được restore. |
| `POST /api/v1/admin/massage/bookings/{bookingCode}/cancel-by-gym` | Gym hủy và phục hồi lượt/quyền lợi theo policy. | `BOOKING_CANCEL_GYM`; theo branch. | BR-024 | Booking không còn hủy được hoặc restoration đã claim. |
| `POST /api/v1/admin/massage/bookings/{bookingCode}/interrupt` | Ghi nhận buổi massage bị gián đoạn; free booking có thể sinh recovery credit sau duyệt, paid booking đi refund. | `BOOKING_MANAGE`; theo branch. | BR-056 đến BR-058, BR-066, BR-069 | Chưa check-in, interruption trùng, lượt đã restore hoặc charge mode không nhất quán. |
