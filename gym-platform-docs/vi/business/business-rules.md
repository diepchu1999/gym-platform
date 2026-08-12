# Quy tắc nghiệp vụ (Business Rules)

> Bản tiếng Việt (canonical). English: [`../../en/business/business-rules.md`](../../en/business/business-rules.md).

## Thành viên & Truy cập chi nhánh

BR-001: Mọi gói tập chính có hiệu lực trên tất cả chi nhánh.

BR-002: Gói tháng, quý, năm check-in không giới hạn theo ngày.

BR-003: Hệ thống vẫn phải chặn quét QR trùng trong cửa sổ thời gian ngắn, kể cả khi gói cho check-in không giới hạn.

BR-004: Hệ thống phải theo dõi riêng home branch, sale branch và chi nhánh check-in thực tế để báo cáo.

BR-067: Member ở trạng thái `INACTIVE` hoặc `SUSPENDED` có thể được quản lý có
thẩm quyền khôi phục về `ACTIVE` khi ghi rõ lý do; thao tác phải được audit.
Member `BLACKLISTED` không được khôi phục qua hệ thống. Việc khôi phục chỉ thay
đổi trạng thái member, không tự kích hoạt lại membership hay hợp đồng đã hết
hiệu lực, bị huỷ hoặc bị đình chỉ.

## Gói Trial

BR-005: Gói trial miễn phí 7 ngày.

BR-006: Trial yêu cầu KYC CCCD được duyệt trước khi kích hoạt.

BR-007: Một CCCD chỉ được dùng trial một lần; đồng thời mỗi member chỉ được cấp
trial một lần, kể cả khi có thể sử dụng CCCD khác.

BR-008: Trial cho 1 lượt check-in gym mỗi ngày.

BR-009: Trial không giới hạn khung giờ vì gym hoạt động 24/24.

BR-010: Trial bao gồm đúng 1 buổi group class dùng thử.

BR-011: Trial không bao gồm private room, quyền lợi massage VIP, hay PT miễn phí.

## VIP

BR-012: Thành viên VIP chỉ dùng private room thông qua booking.

BR-013: Việc dùng private room của VIP bị kiểm soát bởi quota giờ theo tháng.

BR-014: Mỗi lần booking private room tối đa 2 giờ.

BR-015: Thành viên VIP được 3 lượt booking massage miễn phí mỗi tuần.

BR-016: Sau khi dùng hết 3 lượt massage miễn phí trong tuần, các booking massage tiếp theo phải trả phí.

## Quy tắc Booking chung

BR-017: Tài nguyên booking không được trùng (double-book) cho cùng một tài nguyên.

BR-018: Thành viên không được tự đặt các buổi trùng giờ của chính mình.

BR-019: Khách có thể hủy ít nhất 10 giờ trước giờ bắt đầu để được hoàn tiền/buổi/quota.

BR-020: Hủy trong vòng 10 giờ trước giờ bắt đầu thì không hoàn, trừ khi nguyên nhân do phía gym.

BR-021: Nếu khách không đến đúng giờ booking, CSKH gọi xác nhận và có thể giữ chỗ tối đa 30 phút.

BR-022: Sau 30 phút mà khách không đến, booking chuyển thành NO_SHOW.

BR-023: No-show không hoàn tiền/buổi/quota.

BR-024: Nếu gym hủy do PT bận, phòng bảo trì, lớp bị hủy, hoặc sự cố hệ thống, khách được hoàn tiền/buổi/quota.

BR-055: Khách phải đặt lịch trước ít nhất 30 phút so với giờ bắt đầu, để chi nhánh kịp dọn dẹp và chuẩn bị.

## Sự cố khi buổi tập đang diễn ra

BR-056: Các quy tắc BR-057 đến BR-059 chỉ áp dụng khi buổi tập ĐÃ BẮT ĐẦU, tức khách đã check-in. Trước thời điểm đó, việc gym hủy vẫn theo BR-024.

BR-057: Khi buổi tập đang diễn ra phải dừng giữa chừng, mặc định không hoàn tiền, buổi hay quota, kể cả khi khách chủ động dừng.

BR-058: Ngoại lệ được hoàn 100%: (a) khách chấn thương nặng do nhân viên thiếu trách nhiệm hoặc phục vụ không tốt; (b) sự cố cơ sở vật chất như ngập nước hoặc mất điện. Lễ tân lập đề nghị và bắt buộc có quản lý chi nhánh duyệt trước khi hoàn.

BR-059: Nếu PT có việc đột xuất phải nghỉ giữa buổi, khách không được hoàn tiền mà được đổi sang PT khác đang rảnh để tập tiếp ngay tại chỗ. Nếu không có PT nào rảnh, khách nhận một khoản bù đắp tương đương giá buổi tập; hình thức quy đổi (voucher, điểm tích lũy hoặc hình thức khác) do gym quy định và sẽ triển khai sau. Không dời buổi sang ngày khác vì phần thời gian đã tập không thể hoàn tác.

BR-066: Với đề nghị hoàn theo BR-058, hệ thống không được phục hồi tiền, buổi
hay quota trước khi quản lý có thẩm quyền duyệt. Khi duyệt, hệ thống phục hồi
đúng các quyền lợi đã được ghi nhận tại thời điểm xảy ra sự cố và tạo một phiếu
hoàn tiền thủ công `PENDING` cho toàn bộ phần tiền hợp lệ còn có thể hoàn; không
tự giảm số tiền khi nguồn thanh toán không đủ. Kế toán khác người đã duyệt thực
hiện chi tiền ngoài hệ thống rồi đánh dấu phiếu `COMPLETED` kèm ghi chú. Từ chối
là quyết định kết thúc và không phục hồi bất kỳ quyền lợi nào.

## Group Class

BR-025: Group class là dịch vụ bổ sung và bán theo số buổi.

BR-026: Thành viên cần class pass đang hiệu lực hoặc quyền lợi trial mới được đặt group class.

BR-027: Group class có lịch, huấn luyện viên, phòng và sức chứa.

BR-068: Khi một sự cố thuộc BR-058 làm gián đoạn buổi group class đã bắt đầu,
nhân viên ghi nhận sự cố một lần ở cấp buổi học. Hệ thống tạo đề nghị khôi phục
hoặc hoàn tiền riêng cho từng khách đã check-in và đưa các đề nghị vào cùng một
nhóm để quản lý duyệt. Khách chưa check-in không thuộc luồng này và được xử lý
theo quy tắc no-show hoặc gym-cancel tương ứng. Việc duyệt hoặc từ chối nhóm phải
áp dụng nguyên tử cho toàn bộ đề nghị trong nhóm.

BR-028: Không cho đặt khi lớp đã đầy.

BR-029: Không cho trùng lịch huấn luyện viên hoặc phòng.

## PT Booking

BR-030: PT là 1 kèm 1.

BR-031: Một buổi PT mặc định 90 phút.

BR-032: PT chỉ đặt được trong khung 06:00–22:00.

BR-033: Gym hoạt động 24/24 nhưng dịch vụ PT thì không.

BR-034: Khách thanh toán online hoặc tại quầy theo giá 1 buổi PT.

BR-035: Đánh giá PT phải ẩn danh với PT nhưng quản lý thấy được để xử lý nội bộ.

BR-060: Khi một PT được nâng lên hạng mới, pass PT thuộc hạng cũ vẫn được tiếp tục dùng để đặt chính PT đó nếu chính pass này đã có ít nhất một buổi tập hoàn thành với PT đó. Các booking đã tạo không bị ảnh hưởng. Nếu chưa có buổi nào hoàn thành, khách phải dùng pass thuộc hạng mới hoặc chọn PT khác thuộc hạng của pass. Quyền tiếp tục này kết thúc khi pass hết lượt hoặc hết hiệu lực.

## Private Room

BR-036: Private room là tài nguyên giới hạn và phải đặt theo giờ.

BR-037: Mỗi private room có chi nhánh, trạng thái phòng, tình trạng sẵn sàng và lịch booking.

BR-038: Private room không thể đặt khi đang bảo trì, đóng, dọn dẹp, hoặc đã được đặt.

BR-061: Thành viên VIP không đủ quota private room trong tháng vẫn được đặt phòng. Hệ thống sử dụng toàn bộ số phút quota còn lại của tháng booking và chỉ tính phí phần thời gian vượt quota theo giá theo giờ của phòng. Nếu phần phí này không được thanh toán trong thời gian giữ chỗ, booking hết hạn và toàn bộ số phút quota đã giữ được trả lại cho thành viên.

BR-062: Thành viên không phải VIP được đặt private room bằng cách thanh toán toàn bộ thời gian sử dụng theo giá theo giờ của phòng; không được cấp và không tiêu thụ quota private room.

## Massage

BR-039: Dịch vụ massage dành cho thành viên VIP với 3 buổi miễn phí mỗi tuần.

BR-040: Thời lượng massage theo quy trình vận hành và có thể cấu hình nội bộ theo loại dịch vụ.

BR-041: Booking massage phải tránh trùng lịch nhân viên và phòng.

BR-063: Thành viên không phải VIP được đặt dịch vụ massage bằng cách thanh toán toàn bộ giá dịch vụ; không được cấp và không tiêu thụ lượt massage miễn phí. Quyền lợi massage miễn phí hằng tuần tại BR-039 chỉ áp dụng cho thành viên VIP và không giới hạn quyền tiếp cận dịch vụ massage của thành viên thường.

BR-069: Khi một buổi massage đã dùng lượt miễn phí hằng tuần bị gián đoạn theo
BR-058 và đề nghị khôi phục được duyệt, hệ thống cấp một lượt bù dùng một lần
thay vì trả lượt về tuần cũ. Lượt bù được dùng trước quota tuần ở lần đặt massage
tiếp theo, có hiệu lực tối đa 30 ngày kể từ lúc duyệt và không được sống lâu hơn
membership VIP đã sinh ra lượt miễn phí ban đầu. Mỗi interruption chỉ được cấp
tối đa một lượt bù.

## Hợp đồng & Thanh toán

BR-042: Hợp đồng không cần quản lý duyệt.

BR-043: Hợp đồng có thể active sau khi khách ký/xác nhận và thanh toán hợp lệ.

BR-044: Trả góp chỉ áp dụng cho gói quý và năm.

BR-045: Trả góp do công ty tài chính xử lý, ví dụ FE Credit hoặc Home Credit.

BR-046: Gym chỉ coi trả góp là thanh toán hợp lệ khi công ty tài chính đã giải
ngân và hồ sơ ở trạng thái `DISBURSED`. `APPROVED` chỉ có nghĩa hồ sơ đã được
duyệt; tiền chưa về gym nên chưa được kích hoạt hợp đồng/membership.

Đây là quyết định của chủ dự án nhằm tránh rủi ro kích hoạt dịch vụ trước khi
gym thực sự nhận được tiền.

## Sản phẩm, Tồn kho, Pantry

BR-047: Sản phẩm đối tác do gym mua và nhập kho.

BR-048: Tồn kho phải theo dõi theo từng chi nhánh.

BR-049: Bán sản phẩm hoặc pantry phải trừ tồn kho theo cách atomic.

BR-050: Pantry bán cho mọi thành viên trong khung 06:00–22:00.

BR-051: Đồ ăn/uống pantry nên hỗ trợ hạn dùng và theo dõi batch/lô.

BR-064: Với sản phẩm theo dõi theo lô, hệ thống không được bán, chuyển kho hay cấp phát từ lô có ngày hết hạn trước ngày giao dịch, xác định theo múi giờ Asia/Ho_Chi_Minh. Lô không khai báo ngày hết hạn được xem là không có hạn sử dụng và không bị chặn bởi quy tắc này. Quy tắc này không áp dụng cho thao tác điều chỉnh tồn kho nhằm huỷ bỏ hàng hết hạn: nhân viên vẫn phải xuất được hàng hết hạn ra khỏi tồn kho kèm lý do.

## Khuyến mãi

BR-065: Khi mã khuyến mãi được áp dụng cho một đơn chưa thanh toán, hệ thống giữ một lượt sử dụng mã trong tối đa 30 phút. Nếu lượt giữ hết hạn hoặc đơn bị huỷ trước khi thanh toán, lượt sử dụng được giải phóng để có thể dùng lại, và đơn đó không còn được thanh toán theo mức giá đã giảm; khách phải tạo đơn mới hoặc áp lại mã nếu mã còn lượt. Sau khi đơn đã thanh toán, lượt sử dụng được xem là đã tiêu thụ và không được hoàn lại khi đơn được hoàn tiền toàn phần hoặc một phần. Thời hạn 30 phút chỉ áp dụng cho lượt giữ mã, không làm đơn hàng hết hạn hoặc thay đổi vòng đời của đơn.

## Thiết bị

BR-052: Thiết bị được theo dõi theo chi nhánh, khu vực/phòng, trạng thái, số lượng hoặc mã tài sản, và lịch sử bảo trì.

BR-053: Thiết bị có thể được báo hỏng bởi nhân viên hoặc thành viên.

BR-054: Phiếu bảo trì nên theo dõi người phụ trách, trạng thái, chi phí và cách xử lý.
