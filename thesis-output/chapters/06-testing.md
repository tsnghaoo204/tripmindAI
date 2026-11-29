# CHƯƠNG 5. KIỂM THỬ PHẦN MỀM

## 5.1. Mục tiêu kiểm thử

- Kiểm tra tính đúng đắn của các luồng nghiệp vụ chính: xác thực, chuyến đi, lịch trình, ngân sách, hành lý, cộng đồng và quản trị.
- Xác nhận nguyên tắc an toàn của AI: không tự ghi dữ liệu, loại bỏ địa điểm giả, không áp dụng trùng đề xuất và hoàn tác không làm mất chỉnh sửa tay.
- Đảm bảo tách biệt dữ liệu theo chủ sở hữu và phân quyền giữa Người dùng với Quản trị viên.
- Kiểm tra khả năng xử lý lỗi khi các dịch vụ bên ngoài gián đoạn.

## 5.2. Phạm vi kiểm thử

- Xác thực và bảo mật phiên làm việc.
- Quản lý chuyến đi, lịch trình, ngân sách và hành lý.
- Sinh lịch trình tự động, trợ lý AI và đề xuất thay đổi.
- Khám phá địa điểm, cộng đồng và quản trị hệ thống.

## 5.3. Phương pháp và môi trường kiểm thử

- Kiểm thử đơn vị: kiểm tra từng thuật toán và dịch vụ riêng lẻ (tính ngân sách, ước tính chi phí, khoảng cách, tối ưu thứ tự, gợi ý chuẩn bị, xuất lịch, múi giờ).
- Kiểm thử tích hợp API: chạy ứng dụng cùng PostgreSQL 16 và Redis 7.4 thật trong vùng chứa; giả lập dịch vụ AI theo kịch bản định sẵn và mô phỏng lỗi dịch vụ thời tiết để kiểm tra luồng dự phòng.
- Kiểm thử phía giao diện và CI: chạy kiểm thử đơn vị cho bộ đọc sự kiện, trạng thái trò chuyện và kiểm tra kiểu toàn bộ mã nguồn tự động trên GitHub Actions.

## 5.4. Kiểm thử một số chức năng

Các bảng dưới đây tổng hợp kịch bản kiểm thử tiêu biểu trên phiên bản hoàn thiện tháng 11 năm 2026 sau khi chuẩn hóa cơ sở dữ liệu 18 bảng với khóa chính chuỗi tiền tố và bổ sung bộ kiểm soát vượt ngân sách.

### 5.4.1. Kiểm thử chức năng "Xác thực người dùng"

@testcase[KT01]{Kiểm thử chức năng "Xác thực người dùng"}
id: KT_01
desc: Kiểm thử đăng ký, đăng nhập, đổi mật khẩu
branch: Xác thực người dùng
rows:
| 1 | Đăng ký thành công | Email mới, mật khẩu hợp lệ | Tạo tài khoản vai trò Người dùng | Giống đầu ra kỳ vọng |
| 2 | Đăng ký email trùng | Email đã tồn tại | Báo lỗi xung đột, không tạo mới | Giống đầu ra kỳ vọng |
| 3 | Đăng ký mật khẩu ngắn | Mật khẩu dưới 8 ký tự | Báo lỗi dữ liệu không hợp lệ | Giống đầu ra kỳ vọng |
| 4 | Đăng nhập sai mật khẩu | Email đúng, mật khẩu sai | Báo lỗi xác thực | Giống đầu ra kỳ vọng |
| 5 | Dò mật khẩu | Sai 5 lần, lần 6 nhập đúng | Tạm khóa đăng nhập, trả thời gian chờ | Giống đầu ra kỳ vọng |
| 6 | Đổi mật khẩu | Mật khẩu cũ đúng, mật khẩu mới | Cấp phiên mới, hủy các phiên cũ | Giống đầu ra kỳ vọng |
| 7 | Khóa tài khoản | Quản trị viên khóa tài khoản | Phiên hiện tại bị vô hiệu hóa | Giống đầu ra kỳ vọng |
@end

### 5.4.2. Kiểm thử chức năng "Quản lý chuyến đi và lịch trình"

@testcase[KT02]{Kiểm thử chức năng "Quản lý chuyến đi và lịch trình"}
id: KT_02
desc: Kiểm thử tạo chuyến đi, thêm hoạt động, nhân bản, phân quyền
branch: Quản lý chuyến đi, Quản lý lịch trình
rows:
| 1 | Tạo chuyến đi hợp lệ | Điểm đến, ngày đi/về, đoàn đi | Tạo chuyến đi kèm đủ số ngày lịch trình | Giống đầu ra kỳ vọng |
| 2 | Chuyến đi quá dài | Thời gian trên 30 ngày | Từ chối và báo lỗi giới hạn | Giống đầu ra kỳ vọng |
| 3 | Truy cập trái phép | Mở chuyến đi người khác | Phản hồi không tìm thấy | Giống đầu ra kỳ vọng |
| 4 | Thêm hoạt động | Gắn địa điểm từ tìm kiếm | Lưu hoạt động và ghi địa điểm | Giống đầu ra kỳ vọng |
| 5 | Khung giờ sai | Giờ kết thúc trước giờ bắt đầu | Báo lỗi khung giờ không hợp lệ | Giống đầu ra kỳ vọng |
| 6 | Phương án thay thế | Hoạt động ăn uống | Trả về 3 địa điểm thật thay thế | Giống đầu ra kỳ vọng |
| 7 | Nhân bản chuyến đi | Chọn ngày bắt đầu mới | Chép lịch trình và hành lý, bỏ khoản chi | Giống đầu ra kỳ vọng |
@end

### 5.4.3. Kiểm thử chức năng "Sinh lịch trình tự động bằng AI"

@testcase[KT03]{Kiểm thử chức năng "Sinh lịch trình tự động bằng AI"}
id: KT_03
desc: Kiểm thử sinh lịch trình nền và kiểm chứng địa điểm
branch: Sinh lịch trình tự động bằng AI
rows:
| 1 | Có địa điểm bịa đặt | Kết quả gồm điểm thật và điểm ảo | Giữ điểm thật, loại điểm không tồn tại | Giống đầu ra kỳ vọng |
| 2 | Lịch trình không trống | Chuyến đi đã có hoạt động | Từ chối sinh mới để bảo vệ dữ liệu | Giống đầu ra kỳ vọng |
| 3 | Gửi yêu cầu lặp lại | Nhấn sinh lịch trình 2 lần liền | Trả về cùng một tác vụ đang chạy | Giống đầu ra kỳ vọng |
| 4 | Kết quả thiếu trường | Kế hoạch ngày trùng, thiếu mục | Gộp ngày trùng và đọc phần hợp lệ | Giống đầu ra kỳ vọng |
| 5 | Kiểm soát vượt ngân sách | Ngân sách 5 triệu VND, AI trả 14,1 triệu | Tự cân chỉnh về vùng vượt từ 1 đến 3 triệu VND | Giống đầu ra kỳ vọng |
@end

### 5.4.4. Kiểm thử chức năng "Trợ lý AI và đề xuất"

@testcase[KT04]{Kiểm thử chức năng "Trợ lý AI và đề xuất"}
id: KT_04
desc: Kiểm thử vòng lặp công cụ, áp dụng và hoàn tác đề xuất
branch: Trò chuyện với trợ lý AI
rows:
| 1 | Hội thoại gọi công cụ | Mô hình gọi hai công cụ | Trả sự kiện và ghi nhật ký thành công | Giống đầu ra kỳ vọng |
| 2 | Gọi công cụ liên tục | Mô hình lặp gọi không dừng | Tự động dừng sau 8 vòng | Giống đầu ra kỳ vọng |
| 3 | Truyền sai mã chuyến | Tham số trỏ chuyến khác | Bỏ qua, chỉ dùng chuyến đi hiện tại | Giống đầu ra kỳ vọng |
| 4 | Áp dụng đề xuất lần 2 | Áp dụng lại đề xuất đã duyệt | Từ chối, không nhân đôi hoạt động | Giống đầu ra kỳ vọng |
| 5 | Địa điểm không có thật | Đề xuất chứa mã địa điểm ảo | Loại bỏ thao tác không hợp lệ | Giống đầu ra kỳ vọng |
| 6 | Hoàn tác sau sửa tay | Sửa một hoạt động rồi hoàn tác | Giữ phần sửa tay, khôi phục phần còn lại | Giống đầu ra kỳ vọng |
| 7 | Hoàn tác quá hạn | Hoàn tác sau 10 phút | Từ chối và báo hết hạn hoàn tác | Giống đầu ra kỳ vọng |
@end

### 5.4.5. Kiểm thử chức năng "Ngân sách và danh sách chuẩn bị"

@testcase[KT05]{Kiểm thử chức năng "Ngân sách và danh sách chuẩn bị"}
id: KT_05
desc: Kiểm thử cảnh báo ngân sách, khoản chi và gợi ý chuẩn bị
branch: Quản lý ngân sách, Danh sách chuẩn bị
rows:
| 1 | Cảnh báo ngân sách | Chi 89%, 91%, 101% định mức | Không báo, sắp vượt, vượt ngân sách | Giống đầu ra kỳ vọng |
| 2 | Khoản chi sai tiền tệ | Khác tiền tệ chuyến đi | Từ chối lưu khoản chi | Giống đầu ra kỳ vọng |
| 3 | Hoạt động bị bỏ qua | Hoạt động trạng thái bỏ qua | Không cộng vào chi phí ước tính | Giống đầu ra kỳ vọng |
| 4 | Gợi ý theo thời tiết | Ngày mưa, đi biển | Gợi ý áo mưa, đồ bơi kèm lý do | Giống đầu ra kỳ vọng |
| 5 | Dịch vụ thời tiết lỗi | Mất kết nối thời tiết | Bỏ qua nhóm thời tiết và vẫn gợi ý | Giống đầu ra kỳ vọng |
| 6 | Thêm mục trùng lặp | Tên và nhóm đã tồn tại | Không tạo bản ghi trùng | Giống đầu ra kỳ vọng |
@end

### 5.4.6. Kiểm thử chức năng "Bảo mật, cộng đồng và quản trị"

@testcase[KT06]{Kiểm thử chức năng "Bảo mật, cộng đồng và quản trị"}
id: KT_06
desc: Kiểm thử phân quyền, giới hạn tần suất và cộng đồng
branch: Cộng đồng, Quản trị hệ thống
rows:
| 1 | Truy cập trang quản trị | Tài khoản Người dùng thường | Từ chối do thiếu quyền | Giống đầu ra kỳ vọng |
| 2 | Vượt giới hạn tần suất | Hơn 120 yêu cầu mỗi phút | Từ chối và trả thời gian chờ | Giống đầu ra kỳ vọng |
| 3 | Yêu cầu quá dung lượng | Nội dung vượt quá 1 MB | Từ chối, không lộ thông tin lỗi | Giống đầu ra kỳ vọng |
| 4 | Xóa bài người khác | Người dùng thường / Quản trị | Người dùng bị chặn; Quản trị xóa được | Giống đầu ra kỳ vọng |
| 5 | Gắn chuyến đi người khác | Bài viết gắn chuyến không sở hữu | Từ chối liên kết | Giống đầu ra kỳ vọng |
| 6 | Dữ liệu bài viết công khai | Xem chi tiết bài viết | Không lộ email hay vai trò tác giả | Giống đầu ra kỳ vọng |
| 7 | Bật/tắt tri thức điểm đến | Tắt rồi bật một mục tri thức | Loại khỏi ngữ cảnh AI khi tắt | Giống đầu ra kỳ vọng |
@end

## 5.5. Kết quả và đánh giá

@table[T-TESTSUM]{Tổng hợp cấu trúc và kết quả kiểm thử tự động mới nhất}{4.4,4.2,3.4,4.0}
| Bộ kiểm thử | Phạm vi | Số lượng | Kết quả |
|---|---|---|---|
| Backend – kiểm thử đơn vị | 19 lớp kiểm thử (JUnit 5) | 62 lượt chạy | 62 đạt, 0 lỗi |
| Backend – tích hợp API | 14 lớp kiểm thử (Testcontainers) | 57 ca định nghĩa | Biên dịch đạt, chạy trong Docker |
| Frontend – kiểm thử đơn vị | 4 tệp kiểm thử (Vitest) | 18 ca kiểm thử | 18 đạt, 0 lỗi |
| Frontend – kiểm tra kiểu | Toàn bộ mã giao diện (TypeScript) | Toàn dự án | 0 lỗi kiểm tra kiểu |

Tổng cộng hệ thống có 33 lớp kiểm thử Backend (117 phương thức kiểm thử định nghĩa, tương ứng 119 lượt chạy khi tính ca tham số hóa) cùng 4 tệp kiểm thử Frontend (18 ca). Trong đợt nghiệm thu sau chuẩn hóa 18 bảng và khóa chính chuỗi tiền tố, toàn bộ 233 tệp mã nguồn chính và 35 tệp kiểm thử Backend đã biên dịch thành công, 62/62 lượt kiểm thử đơn vị Backend (bao gồm cả kiểm thử ràng buộc enum, chuẩn hóa định danh và khống chế trần vượt ngân sách 1–3 triệu VND) và 18/18 ca kiểm thử cùng kiểm tra kiểu Frontend đều đạt. Các lớp kiểm thử tích hợp Testcontainers yêu cầu dịch vụ Docker đang chạy để khởi tạo vùng chứa PostgreSQL và Redis thật. Một số giới hạn còn tồn tại gồm:

- Chưa đo tỷ lệ bao phủ mã nguồn và chưa chạy kiểm thử chịu tải, quét bảo mật tự động.
- Phía giao diện mới dừng ở kiểm thử đơn vị và kiểm tra kiểu, chưa có kiểm thử tự động đầu – cuối.
- Các bài kiểm thử AI dùng bộ giả lập phản hồi cố định thay cho mô hình thực qua 9router.
- Hai tính năng cộng đồng mở rộng (tạo bài tổng kết bằng AI và sao chép lịch trình từ cộng đồng) chưa có ca kiểm thử tự động riêng.
