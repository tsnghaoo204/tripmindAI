# CHƯƠNG 1. CƠ SỞ LÝ THUYẾT VÀ CÔNG NGHỆ

## 1.1. Tổng quan về nền tảng TripMind

TripMind là nền tảng web hỗ trợ lập kế hoạch và quản lý chuyến du lịch thông minh, lấy chuyến đi làm trung tâm điều phối toàn bộ dữ liệu nghiệp vụ: lịch trình chi tiết theo từng ngày, ngân sách chi tiêu, danh sách hành lý chuẩn bị và lịch sử hội thoại với trợ lý AI. Vòng đời của chuyến đi được quản lý xuyên suốt qua ba giai đoạn: chuẩn bị trước chuyến đi, trải nghiệm trong chuyến đi và đánh giá chia sẻ sau hành trình.

Điểm đột phá của TripMind là ứng dụng trí tuệ nhân tạo theo mô hình tác tử AI Agent có kiểm soát. Trợ lý AI được cấp quyền gọi các công cụ nghiệp vụ để tra cứu lịch trình, tính toán chi phí, truy vấn thời tiết thực tế và tìm kiếm địa điểm, nhưng tuyệt đối không tự ý ghi đè cơ sở dữ liệu. Mọi thay đổi lịch trình đều được đóng gói thành các đề xuất có thể xem trước, chấp thuận hoặc hoàn tác an toàn theo nguyên tắc con người giữ quyền quyết định cuối cùng. Đồng thời, hệ thống kết hợp dữ liệu do cộng đồng chia sẻ với quy trình kiểm duyệt tri thức của quản trị viên để nâng cao độ tin cậy và cá nhân hóa trải nghiệm du lịch.

@fig{ASSET-IMG-001}{Minh họa đề tài nền tảng lập kế hoạch du lịch thông minh}

## 1.2. Mô hình ngôn ngữ lớn và tác tử AI

Mô hình ngôn ngữ lớn LLM là mô hình học sâu có khả năng hiểu và sinh văn bản tự nhiên, được ứng dụng trong hệ thống để bóc tách thông tin chuyến đi từ câu mô tả tự do và hỗ trợ hội thoại. Nhằm khắc phục hạn chế ảo giác và thiếu dữ liệu thời gian thực của LLM, hệ thống áp dụng cơ chế gọi công cụ Tool Calling theo mô hình tác tử AI [3], [4]. Chuỗi xử lý “suy luận – gọi công cụ – quan sát kết quả” được giới hạn chặt chẽ về số vòng lặp và thời gian thực thi, đồng thời ghi nhật ký đầy đủ mọi thao tác.

Nhằm bảo đảm an toàn dữ liệu, hệ thống tuân thủ nghiêm ngặt nguyên tắc con người trong vòng lặp Human-in-the-loop: tác tử AI chỉ tạo đề xuất thay đổi, việc cập nhật cơ sở dữ liệu hoàn toàn do người dùng quyết định. Toàn bộ địa điểm do AI gợi ý đều được kiểm chứng tính có thật qua dịch vụ bản đồ thực tế; các mục không xác minh được sẽ bị loại bỏ kèm lý do cụ thể. Ngoài ra, quản trị viên có thể bổ sung ngữ cảnh địa phương thông qua tập tri thức điểm đến đã qua thẩm định.

## 1.3. Công nghệ phía máy chủ

Phía máy chủ của hệ thống được xây dựng trên nền tảng Java 21 và Spring Boot 3.4 [7], khai thác cơ chế luồng ảo Virtual Threads nhằm xử lý đồng thời hiệu quả các tác vụ chờ vào ra như gọi dịch vụ AI và API bản đồ bên ngoài. Tầng bảo mật sử dụng Spring Security [8] kết hợp chuẩn mã phiên JSON Web Token [5] và băm mật khẩu bằng BCrypt, đồng thời quản lý số phiên bản mã phiên để vô hiệu hóa tức thì các phiên cũ khi tài khoản đổi mật khẩu hoặc bị khóa.

Dữ liệu quan hệ được lưu trữ trong hệ quản trị PostgreSQL 16 [10], kết hợp Spring Data JPA và Hibernate để quản lý giao dịch và bảo đảm toàn vẹn quan hệ đa cấp, tận dụng kiểu dữ liệu JSONB cho các cấu trúc thay đổi linh hoạt. Thư viện Spring AI [9] cung cấp tầng tích hợp mô hình ngôn ngữ lớn theo chuẩn OpenAI, hỗ trợ khai báo công cụ nghiệp vụ an toàn. Hệ thống sử dụng bộ đệm Redis và Redisson [11] để giới hạn tần suất truy cập, lưu đệm thông tin thời tiết và vận hành hàng đợi xử lý nền cho tác vụ sinh lịch trình.

## 1.4. Công nghệ phía máy khách

Giao diện người dùng được xây dựng bằng React 19 kết hợp TypeScript 5 và công cụ dựng Vite 6 [12], bảo đảm tính an toàn kiểu dữ liệu và tốc độ tải trang tối ưu. Hệ thống định tuyến tệp tin an toàn kiểu được quản lý bởi TanStack Router, kết hợp TanStack Query [13] để tự động hóa việc lưu bộ đệm, đồng bộ dữ liệu máy chủ và quản lý trạng thái tải trang.

Về mặt thiết kế trực quan, giao diện sử dụng Tailwind CSS kết hợp thư viện thành phần Radix UI nhằm hỗ trợ toàn diện thiết kế đáp ứng trên mọi kích thước màn hình cùng hai chế độ giao diện sáng và tối. Thư viện bản đồ Leaflet được tích hợp để hiển thị trực quan tọa độ điểm đến, vị trí các hoạt động trong ngày và lộ trình di chuyển của chuyến đi.

## 1.5. Dịch vụ bên thứ ba

- Google Places API [14]: tìm kiếm địa điểm theo văn bản, lấy thông tin chi tiết gồm tọa độ, đánh giá, mức giá và địa chỉ làm nguồn địa điểm có thật cho người dùng và AI. Google Time Zone API được dùng để xác định múi giờ của điểm đến mới.
- Open-Meteo [15]: cung cấp dự báo thời tiết, dữ liệu thời tiết lịch sử và dịch vụ mã hóa địa lý, không yêu cầu khóa truy cập.
- Dịch vụ LLM tương thích chuẩn OpenAI: cung cấp năng lực hiểu ngôn ngữ và gọi công cụ cho trợ lý AI.

## 1.6. Công cụ triển khai và kiểm thử

- Docker và Docker Compose: đóng gói và khởi chạy đồng bộ các dịch vụ cơ sở dữ liệu, bộ nhớ đệm và máy chủ ứng dụng.
- GitHub Actions: tự động biên dịch, kiểm tra kiểu, kiểm tra quy tắc mã và chạy kiểm thử mỗi khi có thay đổi mã nguồn.
- JUnit 5, Testcontainers [16] và Vitest: viết kiểm thử đơn vị và kiểm thử tích hợp; Testcontainers khởi tạo PostgreSQL và Redis thật trong vùng chứa để kiểm thử gần với môi trường vận hành.
