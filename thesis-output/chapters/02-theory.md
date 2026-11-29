# CHƯƠNG 1. CƠ SỞ LÝ THUYẾT VÀ CÔNG NGHỆ

## 1.1. Tổng quan về nền tảng TripMind

### 1.1.1. Định nghĩa

TripMind là ứng dụng web hỗ trợ lập kế hoạch và quản lý chuyến du lịch tự túc. Hệ thống cho phép người dùng tạo chuyến đi, sắp xếp lịch trình theo ngày, theo dõi ngân sách, chuẩn bị hành lý và sử dụng trợ lý AI dựa trên dữ liệu địa điểm thực tế để xem xét, phê duyệt thay đổi.

@fig{ASSET-IMG-001}{Minh họa đề tài nền tảng lập kế hoạch du lịch thông minh}

### 1.1.2. Đặc điểm

- Lấy chuyến đi làm trung tâm: toàn bộ lịch trình, chi tiêu, hành lý và hội thoại AI gắn với từng chuyến đi.
- Quản lý theo ba giai đoạn: theo dõi trước, trong và sau chuyến đi theo múi giờ địa phương của điểm đến.
- Gọi công cụ nghiệp vụ thực tế: trợ lý AI được phép tra cứu lịch trình, ngân sách, thời tiết và tìm địa điểm thực.
- Kiểm soát ngân sách chặt chẽ: tổng dự toán lịch trình sinh tự động được hiệu chỉnh về vùng an toàn so với ngân sách mục tiêu (tránh vượt ngưỡng bất hợp lý từ mô hình thô).
- Con người giữ quyền quyết định: thay đổi do AI đề xuất chỉ lưu ở trạng thái chờ duyệt để người dùng áp dụng hoặc hoàn tác.
- Kiểm chứng địa điểm và tri thức cộng đồng: loại bỏ địa điểm không xác minh được và tận dụng kinh nghiệm du lịch đã kiểm duyệt.

Tổng quan 6 phân hệ nghiệp vụ chính của hệ thống được hệ thống hóa trong Bảng {tab:T-MODULES}.

@table[T-MODULES]{Tổng hợp 6 phân hệ chức năng cốt lõi của TripMind}{1.2,4.4,10.4}
| STT | Phân hệ | Nhiệm vụ chính |
|---|---|---|
| 1 | Xác thực và tài khoản | Đăng ký, đăng nhập JWT, băm mật khẩu BCrypt, quản lý hồ sơ, thu hồi phiên qua số phiên bản mã thông báo và chống dò mật khẩu. |
| 2 | Chuyến đi và lịch trình | Khởi tạo chuyến đi thủ công hoặc bóc tách từ mô tả, tổ chức hoạt động theo ngày, bản đồ lộ trình trực quan, ước tính chi phí và chọn điểm thay thế. |
| 3 | Trợ lý AI và sinh lịch trình | Sinh lịch trình nền bất đồng bộ, trò chuyện gọi công cụ kiểm chứng địa điểm thực, tạo và áp dụng đề xuất kèm cơ chế hoàn tác trong 10 phút. |
| 4 | Ngân sách và hành lý | Theo dõi tổng dự toán, chi phí thực tế, cảnh báo khi vượt 90% hoặc quá ngân sách, danh sách chuẩn bị và gợi ý tự động theo thời tiết. |
| 5 | Khám phá và cộng đồng | Tra cứu địa điểm thực, lưu hoặc đánh giá địa điểm của bản thân, đăng bài chia sẻ kinh nghiệm, dùng AI tạo tổng kết, bình chọn và sao chép lịch trình. |
| 6 | Quản trị hệ thống | Quản lý tài khoản người dùng, giám sát chuyến đi toàn hệ thống, quản trị kho tri thức điểm đến và thống kê vận hành AI. |

### 1.1.3. Lợi ích

- Đối với người dùng:
  - Tiết kiệm thời gian lên kế hoạch nhờ bóc tách mô tả tự nhiên và tự động gợi ý lịch trình.
  - Quản lý tập trung lịch trình, bản đồ, ngân sách, thời tiết và danh sách chuẩn bị tại một nơi.
  - Chủ động kiểm soát dữ liệu chuyến đi vì mọi thay đổi từ AI đều qua bước phê duyệt.
- Đối với nhóm phát triển:
  - Rèn luyện kỹ năng phân tích, thiết kế kiến trúc phân lớp và cơ sở dữ liệu quan hệ.
  - Thực hành tích hợp dịch vụ AI qua cổng 9router, xử lý tác vụ nền và truyền dữ liệu thời gian thực.
  - Tích lũy kinh nghiệm bảo mật phiên làm việc, kiểm thử tự động và tích hợp liên tục.

### 1.1.4. Thách thức

- Độ tin cậy của AI: mô hình có thể gợi ý địa điểm không có thật nên cần đối chiếu với nguồn bản đồ thực.
- An toàn khi cập nhật dữ liệu: việc áp dụng và hoàn tác đề xuất phải minh bạch, không ghi đè phần người dùng đã sửa tay.
- Phụ thuộc dịch vụ ngoài: kết nối AI, bản đồ và thời tiết có thể gián đoạn nên cần cơ chế dự phòng và giới hạn tần suất.

### 1.1.5. Xu hướng phát triển

- Kết nối linh hoạt nhiều mô hình AI qua cổng trung gian chuẩn hóa để dễ thay đổi nhà cung cấp.
- Cá nhân hóa lịch trình theo sở thích, ngân sách, thời tiết và đặc điểm nhóm du lịch.
- Kết hợp bản đồ số, dữ liệu mở và đánh giá cộng đồng để nâng cao độ tin cậy gợi ý.

## 1.2. Cơ chế tích hợp AI qua 9router

### 1.2.1. Tổng quan về cổng kết nối 9router

TripMind không tự xây dựng hay vận hành dịch vụ mô hình ngôn ngữ riêng. Hệ thống sử dụng **9router** làm cổng kết nối trung gian theo chuẩn OpenAI; người vận hành chỉ cần thêm khóa API của các mô hình AI vào 9router và cấu hình danh sách mô hình sử dụng cho máy chủ.

Lý do sử dụng 9router:

- Thống nhất một điểm gọi duy nhất cho mọi tính năng AI như phân tích mô tả, sinh lịch trình, trợ lý chat và soạn bài tổng kết.
- Dễ thêm mới hoặc chuyển đổi giữa nhiều mô hình AI bằng cách nhập khóa API trên 9router mà không phải sửa mã nguồn.
- Hỗ trợ dự phòng theo thứ tự: nếu một mô hình gặp lỗi, ứng dụng tự động thử lại và chuyển sang mô hình kế tiếp.

### 1.2.2. Điều phối công cụ và kiểm soát an toàn phía ứng dụng

9router chỉ đảm nhiệm việc chuyển tiếp yêu cầu tới mô hình AI và nhận kết quả trả về. Toàn bộ quy trình điều phối, giới hạn và bảo vệ dữ liệu do máy chủ ứng dụng trực tiếp thực hiện:

- Gọi công cụ có kiểm soát: máy chủ cung cấp sẵn hàm tra cứu chuyến đi, tìm địa điểm, tính chi phí và xem thời tiết; mô hình chỉ yêu cầu gọi hàm, còn ứng dụng thực thi, giới hạn số vòng và thời gian chạy.
- Phê duyệt thay đổi: trợ lý AI chỉ tạo đề xuất chờ duyệt, không tự ghi đè dữ liệu lịch trình.
- Kiểm chứng địa điểm: mọi địa điểm gợi ý phải khớp kết quả từ Google Places hoặc cơ sở dữ liệu.
- Suy giảm an toàn: khi thiếu khóa API hoặc 9router lỗi, các chức năng chính của ứng dụng vẫn hoạt động bình thường.

## 1.3. Công nghệ phía máy chủ

### 1.3.1. Java và Spring Boot

Máy chủ sử dụng Java 21 và Spring Boot 3.4 [5] để xây dựng hệ thống RESTful API phân lớp.

- Hỗ trợ luồng ảo (Virtual Threads) xử lý hiệu quả các tác vụ chờ mạng tới 9router, bản đồ và thời tiết.
- Tích hợp sẵn kiểm thực dữ liệu đầu vào, quản lý giao dịch và tài liệu OpenAPI.

### 1.3.2. Spring Security và JSON Web Token

Hệ thống kết hợp Spring Security [6] và chuẩn JSON Web Token (JWT) [3] để xác thực không trạng thái.

- Mật khẩu được băm an toàn bằng thuật toán BCrypt.
- Quản lý số phiên bản mã thông báo để vô hiệu hóa tức thì các phiên cũ khi đổi mật khẩu hoặc khóa tài khoản.

### 1.3.3. PostgreSQL và Spring Data JPA

Dữ liệu quan hệ được lưu trên PostgreSQL 16 [8], truy xuất thông qua Spring Data JPA và Hibernate.

- Đảm bảo toàn vẹn ràng buộc giữa chuyến đi, ngày, hoạt động, chi tiêu và đề xuất AI.
- Hỗ trợ kiểu JSONB lưu linh hoạt thông tin đoàn đi và chi tiết thay đổi trong đề xuất.

### 1.3.4. Spring AI

Spring AI [7] đóng vai trò thư viện kết nối phía Java, gửi yêu cầu theo chuẩn OpenAI tới cổng 9router.

- Chuẩn hóa lời nhắc và lịch sử hội thoại, không phụ thuộc cố định vào một nhà cung cấp AI.
- Hỗ trợ khai báo danh sách công cụ nghiệp vụ để mô hình gọi khi cần tra cứu dữ liệu.

### 1.3.5. Redis và Redisson

Redis [9] và Redisson đảm nhiệm lưu trữ bộ nhớ đệm và điều phối xử lý bất đồng bộ.

- Giới hạn tần suất gọi API, tạm khóa đăng nhập sai và lưu đệm thời tiết, địa điểm.
- Vận hành hàng đợi tin cậy, khóa phân tán và kênh phát tiến độ cho tác vụ sinh lịch trình nền.

## 1.4. Công nghệ phía máy khách

### 1.4.1. React, TypeScript và Vite

Giao diện web một trang được xây dựng bằng React 19 [10], TypeScript 5 và Vite 6.

- Tái sử dụng linh hoạt các thành phần giao diện lịch trình, bản đồ, ngân sách và trò chuyện AI.
- Kiểm tra kiểu tĩnh giúp phát hiện lỗi sớm và đồng bộ chặt chẽ với cấu trúc API.

### 1.4.2. TanStack Router và TanStack Query

Bộ thư viện TanStack [11] quản lý điều hướng trang và đồng bộ dữ liệu máy chủ.

- TanStack Router định tuyến theo tệp và kiểm tra quyền truy cập trang người dùng, quản trị.
- TanStack Query tự động lưu bộ đệm, làm mới dữ liệu và quản lý trạng thái tải, lỗi.

### 1.4.3. Tailwind CSS, Radix UI và bản đồ tương tác Leaflet

Phần giao diện trực quan và bản đồ sử dụng Tailwind CSS 4, Radix UI cùng thư viện Leaflet kết hợp dữ liệu nền OpenStreetMap và Google Places.

- Hỗ trợ thiết kế đáp ứng đa màn hình, chế độ sáng/tối và hộp thoại chuẩn truy cập.
- Tích hợp bản đồ tương tác hiển thị tọa độ điểm đến, đánh dấu vị trí từng hoạt động theo ngày, hiện chi tiết địa điểm khi nhấn chọn và vẽ tuyến đường di chuyển giữa các điểm.

## 1.5. Dịch vụ bên thứ ba

- **9router**: cổng trung gian nhận API key của các mô hình AI bên ngoài và cung cấp giao diện chuẩn OpenAI cho các tính năng thông minh.
- **Google Places API và Google Time Zone API** [12]: tìm kiếm địa điểm có thật, lấy thông tin chi tiết và xác định múi giờ điểm đến.
- **Open-Meteo** [13]: cung cấp dự báo thời tiết, dữ liệu khí hậu lịch sử và mã hóa địa lý, không cần khóa API.

## 1.6. Công cụ triển khai và kiểm thử

- **Docker và Docker Compose**: đóng gói và chạy đồng bộ cơ sở dữ liệu, bộ nhớ đệm và máy chủ ứng dụng.
- **GitHub Actions**: tự động kiểm tra kiểu dữ liệu, quy tắc mã nguồn và chạy kiểm thử khi có thay đổi.
- **JUnit 5, Testcontainers [14] và Vitest**: kiểm thử đơn vị và tích hợp với PostgreSQL, Redis thật trong vùng chứa cùng kiểm thử phía giao diện.
