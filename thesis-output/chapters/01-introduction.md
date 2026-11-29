# MỞ ĐẦU

## 1. Lý do chọn đề tài

Nhu cầu du lịch tự túc ngày càng phổ biến, tuy nhiên việc lập kế hoạch cho một chuyến đi vẫn tốn nhiều thời gian. Người dùng phải tự tìm địa điểm ăn uống, tham quan, lưu trú trên nhiều ứng dụng khác nhau, tự ước tính chi phí, theo dõi thời tiết và sắp xếp thứ tự di chuyển trong ngày nên dễ bỏ sót thông tin.

Sự phát triển của các dịch vụ trí tuệ nhân tạo cho phép hỗ trợ lập kế hoạch bằng ngôn ngữ tự nhiên. Dù vậy, nếu chỉ dùng một chatbot thông thường, câu trả lời dễ thiếu chính xác hoặc không gắn với dữ liệu thực tế của người dùng. Do đó, đề tài “XÂY DỰNG ỨNG DỤNG WEB LẬP KẾ HOẠCH DU LỊCH THÔNG MINH TRIPMIND AI” được thực hiện nhằm xây dựng nền tảng quản lý chuyến đi tập trung, kết nối các mô hình AI bên ngoài qua cổng 9router cùng các công cụ dữ liệu thực và cơ chế phê duyệt thay đổi an toàn.

## 2. Mục tiêu đề tài

Mục tiêu của đề tài là xây dựng hệ thống web hỗ trợ lập kế hoạch và quản lý chuyến du lịch với các chức năng chính:

- Đăng ký, đăng nhập và quản lý tài khoản bằng xác thực mã thông báo, thu hồi phiên cũ khi đổi mật khẩu.
- Khởi tạo chuyến đi theo biểu mẫu hoặc bóc tách tự động từ câu mô tả tự nhiên.
- Quản lý lịch trình theo ngày kèm bản đồ trực quan, ước tính chi phí và gợi ý địa điểm thay thế.
- Sinh lịch trình tự động và trò chuyện với trợ lý AI có kiểm chứng địa điểm thực, duyệt đề xuất và hoàn tác.
- Quản lý ngân sách, chi tiêu thực tế, cảnh báo vượt ngân sách và danh sách chuẩn bị theo thời tiết.
- Khám phá địa điểm, chia sẻ bài viết cộng đồng, sao chép lịch trình, tạo bài tổng kết và quản trị hệ thống.

## 3. Đối tượng và phạm vi

Đối tượng sử dụng hệ thống gồm người dùng du lịch tự túc và quản trị viên vận hành nền tảng. Phạm vi đề tài tập trung vào ứng dụng web giao diện tiếng Việt, đáp ứng trên máy tính và thiết bị di động với đơn vị tiền tệ mặc định là đồng Việt Nam. Các nghiệp vụ đặt vé, thanh toán trực tuyến và ứng dụng di động gốc nằm ngoài phạm vi đồ án.

## 4. Phương pháp thực hiện

- Nghiên cứu quy trình lập kế hoạch du lịch, cách tích hợp mô hình AI bên ngoài qua cổng 9router và cơ chế gọi công cụ có kiểm duyệt.
- Khảo sát và đặc tả yêu cầu chức năng, phi chức năng của hệ thống.
- Phân tích và thiết kế hướng đối tượng bằng ngôn ngữ UML [1], [2] với biểu đồ use case, hoạt động, tuần tự, lớp và ERD.
- Cài đặt theo kiến trúc client – server với Spring Boot, React, PostgreSQL, Redis và chạy kiểm thử tự động trong quy trình tích hợp liên tục.

## 5. Bố cục báo cáo

Ngoài phần mở đầu và kết luận, báo cáo gồm năm chương:

- Chương 1: Cơ sở lý thuyết và công nghệ — tổng quan về TripMind, cơ chế tích hợp AI qua 9router và các công nghệ sử dụng.
- Chương 2: Phân tích và đặc tả yêu cầu — mô tả bài toán, yêu cầu hệ thống, biểu đồ và đặc tả use case.
- Chương 3: Thiết kế hệ thống — kiến trúc tổng thể, biểu đồ thiết kế các chức năng, thiết kế cơ sở dữ liệu và giao diện.
- Chương 4: Cài đặt và triển khai — công nghệ, kiến trúc Backend, Frontend, tác tử AI, triển khai và giao diện thực tế.
- Chương 5: Kiểm thử phần mềm — mục tiêu, phạm vi, phương pháp, bảng kịch bản kiểm thử và đánh giá kết quả.
