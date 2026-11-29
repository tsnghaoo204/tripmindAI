# KẾT LUẬN

## 1. Kết quả đạt được

Đề tài “XÂY DỰNG ỨNG DỤNG WEB LẬP KẾ HOẠCH DU LỊCH THÔNG MINH TRIPMIND AI” đã hoàn thành các mục tiêu đề ra và xây dựng thành công nền tảng hỗ trợ du lịch tự túc toàn diện:

- Quản lý chuyến đi và lịch trình trực quan: hỗ trợ tạo chuyến đi thủ công hoặc bóc tách từ mô tả tự nhiên, theo dõi dòng thời gian theo ngày kèm bản đồ tương tác Leaflet và dữ liệu địa điểm Google Places.
- Thiết kế cơ sở dữ liệu nhất quán 100%: chuẩn hóa lược đồ PostgreSQL còn đúng 18 bảng với khóa chính chuỗi định danh có tiền tố dài tối đa 20 ký tự, đồng bộ hoàn toàn giữa cơ sở dữ liệu, mã nguồn Backend, Frontend, biểu đồ thiết kế và báo cáo.
- Tích hợp trợ lý AI an toàn qua 9router: kết nối linh hoạt các mô hình AI bên ngoài qua API key, hỗ trợ sinh lịch trình có kiểm soát trần vượt ngân sách hợp lý (1 đến 3 triệu VND với đơn vị VND), kiểm chứng địa điểm thực, phê duyệt và hoàn tác trong 10 phút.
- Theo dõi tài chính, hành lý và cộng đồng: quản lý chi tiêu kèm cảnh báo vượt ngân sách, gợi ý danh mục chuẩn bị theo thời tiết, chia sẻ bài viết và quản trị tri thức điểm đến.
- Bảo đảm chất lượng và an toàn: áp dụng kiểm soát quyền sở hữu, giới hạn tần suất, thu hồi phiên JWT; biên dịch thông suốt cả 35 tệp kiểm thử máy chủ (33 lớp với 117 phương thức kiểm thử định nghĩa), đạt 62/62 lượt kiểm thử đơn vị máy chủ cùng 18/18 ca kiểm thử và kiểm tra kiểu giao diện không lỗi.

## 2. Hạn chế của hệ thống

- Cơ chế phiên sử dụng mã JWT đơn lẻ thời hạn 24 giờ, chưa có cặp Refresh Token và quản lý phiên tập trung.
- Chưa tích hợp gửi email xác thực, khôi phục mật khẩu và máy chủ lưu trữ tệp ảnh tải lên trực tiếp.
- Chưa triển khai tính năng kéo thả sắp xếp lịch trình, quy đổi tỷ giá tự động và chia chi phí nhóm.

## 3. Hướng phát triển trong tương lai

- Bổ sung Refresh Token, xác thực email và tích hợp lưu trữ ảnh trực tiếp trên dịch vụ đám mây.
- Mở rộng tính năng cộng tác theo nhóm cho phép nhiều thành viên cùng chỉnh sửa chuyến đi và chia hóa đơn.
- Nâng cấp khả năng tìm kiếm tri thức điểm đến theo ngữ nghĩa và phát triển phiên bản ứng dụng di động.
