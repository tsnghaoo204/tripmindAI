# KẾT LUẬN

## 1. Kết quả đạt được

Đề tài “XÂY DỰNG ỨNG DỤNG WEB LẬP KẾ HOẠCH DU LỊCH THÔNG MINH TRIPMIND AI” đã hoàn thành xuất sắc các mục tiêu nghiên cứu và phát triển phần mềm đề ra, xây dựng thành công ứng dụng web phân lớp hiện đại phục vụ toàn diện vòng đời du lịch:
- Quản lý chuyến đi và lịch trình trực quan: Hỗ trợ người dùng tạo lập chuyến đi thủ công hoặc tự động bóc tách từ câu mô tả ngôn ngữ tự nhiên; sắp xếp và theo dõi dòng thời gian hoạt động theo từng ngày kết hợp định vị bản đồ số tương tác.
- Ứng dụng tác tử AI an toàn và tin cậy: Tích hợp trợ lý AI theo cơ chế gọi công cụ nghiệp vụ, hỗ trợ tự động sinh lịch trình hoàn chỉnh từ nguồn địa điểm có thật và đề xuất điều chỉnh lịch trình có thể kiểm tra, phê duyệt hoặc hoàn tác an toàn theo nguyên tắc con người giữ quyền quyết định.
- Quản lý tài chính, hành lý và cộng đồng: Kiểm soát chi phí thực tế với hạn mức chi tiêu hàng ngày, cảnh báo nguy cơ vượt ngân sách; tự động gợi ý danh mục chuẩn bị theo điều kiện thời tiết; mở rộng mạng xã hội chia sẻ kinh nghiệm và cung cấp bảng điều khiển quản trị tri thức du lịch chuyên sâu.
- Đảm bảo chất lượng và bảo mật: Hệ thống áp dụng kiểm soát quyền sở hữu nghiêm ngặt, chống dò quét tài khoản, phân quyền chặt chẽ; toàn bộ 116 ca kiểm thử tích hợp phía máy chủ và 18 ca kiểm thử phía giao diện đều đạt kết quả tuyệt đối.

## 2. Hạn chế của hệ thống

- Phiên làm việc hiện tại sử dụng mã JWT đơn lẻ thời hạn 24 giờ, chưa tích hợp cơ chế cấp phát mã làm mới Refresh Token và lưu vết phiên tập trung phía máy chủ.
- Chưa tích hợp dịch vụ gửi thư điện tử để xác thực tài khoản đăng ký và khôi phục mật khẩu tự động; tệp hình ảnh đính kèm hiện nhận qua đường dẫn URL trực tuyến thay vì lưu trữ trực tiếp trên máy chủ tệp chuyên dụng.
- Một số tiện ích nâng cao như kéo thả hoạt động trên dòng thời gian, quy đổi tỷ giá ngoại tệ và phân chia chi phí nhóm cho nhiều thành viên chưa được triển khai hoàn chỉnh trên giao diện người dùng.

## 3. Hướng phát triển trong tương lai

- Nâng cấp bảo mật phiên với cặp mã Access Token và Refresh Token, bổ sung dịch vụ gửi email xác minh và cho phép người dùng tải ảnh trực tiếp lên hệ thống lưu trữ đám mây.
- Bổ sung tính năng cộng tác thời gian thực cho phép nhóm bạn cùng tham gia chỉnh sửa một chuyến đi, tích hợp tiện ích tính toán và chia đều hóa đơn chi tiêu.
- Nâng cấp năng lực gợi ý của tác tử AI bằng kỹ thuật tìm kiếm ngữ nghĩa trên cơ sở dữ liệu véc-tơ, đồng thời phát triển phiên bản ứng dụng di động để phục vụ người dùng tiện lợi hơn trong suốt chuyến đi.
