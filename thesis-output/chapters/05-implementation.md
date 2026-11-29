# CHƯƠNG 4. CÀI ĐẶT VÀ TRIỂN KHAI HỆ THỐNG TRIPMIND

## 4.1. Cài đặt Backend

### 4.1.1. Công nghệ sử dụng

@table[T-BE]{Công nghệ sử dụng phía Backend}{3.4,3.8,8.8}
| Thành phần | Công nghệ | Vai trò và lý do lựa chọn |
|---|---|---|
| Ngôn ngữ | Java 21 | Kiểu tĩnh ổn định, hỗ trợ luồng ảo xử lý đồng thời các tác vụ chờ mạng. |
| Framework | Spring Boot 3.4 | Cấu hình tự động, máy chủ nhúng, hỗ trợ kiểm thực dữ liệu và giao dịch. |
| Bảo mật | Spring Security, JWT | Xác thực không trạng thái, phân quyền theo vai trò, băm mật khẩu BCrypt. |
| Truy cập dữ liệu | Spring Data JPA, Hibernate | Ánh xạ thực thể – bảng, kiểm tra khớp lược đồ khi khởi động. |
| Cơ sở dữ liệu | PostgreSQL 16 | Toàn vẹn quan hệ, khóa ngoại, kiểm tra ràng buộc và kiểu JSONB. |
| Đệm & hàng đợi | Redis 7.4, Redisson | Giới hạn tần suất, lưu đệm thời tiết/địa điểm, hàng đợi và khóa phân tán. |
| Lưu trữ đối tượng | MinIO (S3 API) | Lưu trữ tập trung ảnh đại diện, ảnh bài viết và địa điểm theo định dạng đối tượng MinIO; tải tệp qua MinIO Java SDK 8.5. |
| Tích hợp AI | Spring AI 1.0 | Gửi yêu cầu chuẩn OpenAI tới cổng 9router và khai báo công cụ gọi hàm. |
| Tài liệu & kiểm thử | OpenAPI, JUnit 5, Testcontainers | Tự sinh tài liệu API; kiểm thử đơn vị và tích hợp với vùng chứa thật. |

### 4.1.2. Mô hình kiến trúc Backend

- Lớp bộ lọc bảo mật: kiểm tra kích thước yêu cầu, xác thực mã phiên JWT, đối chiếu phiên bản mã và giới hạn tần suất truy cập.
- Lớp điều khiển: tiếp nhận yêu cầu REST API, kiểm thực dữ liệu đầu vào và trả về kết quả hoặc luồng sự kiện SSE.
- Lớp dịch vụ nghiệp vụ: xử lý quy tắc chuyến đi, lịch trình, ngân sách, hành lý và kiểm tra quyền sở hữu dữ liệu.
- Mô-đun tác tử AI và kết nối ngoài: điều phối vòng lặp gọi công cụ, quản lý đề xuất và gọi 9router, Google Places, Open-Meteo.
- Lớp truy cập dữ liệu: giao tiếp với PostgreSQL qua Spring Data JPA và xử lý ngoại lệ tập trung.

@fig{DGM-ARC-002-backend}{Mô hình kiến trúc Backend}

### 4.1.3. Cơ chế bảo mật

@table[T-SEC]{Các biện pháp bảo mật đã cài đặt}{4.2,11.8}
| Biện pháp | Cách thực hiện |
|---|---|
| Xác thực & thu hồi phiên | Mã phiên JWT hiệu lực 24 giờ; đổi mật khẩu hoặc khóa tài khoản sẽ tăng số phiên bản để hủy mã cũ. |
| Phân quyền & sở hữu | Trang quản trị yêu cầu vai trò Quản trị viên; truy cập dữ liệu người khác trả về không tìm thấy. |
| Chống dò mật khẩu | Khóa đăng nhập tạm thời sau 5 lần sai theo email hoặc 20 lần theo IP trong 5 phút. |
| Giới hạn tần suất & dữ liệu | Tối đa 120 yêu cầu/phút, 20 lượt AI/giờ; giới hạn nội dung 1 MB và chỉ nhận đường dẫn ảnh HTTPS. |
| An toàn tác tử AI | Định danh chuyến đi lấy từ máy chủ; nội dung cộng đồng đánh dấu không tin cậy; đề xuất cần người dùng duyệt. |
| Quản lý cấu hình | Khóa bí mật nạp qua biến môi trường; giới hạn nguồn CORS hợp lệ; CSDL và Redis chỉ mở nội bộ. |

### 4.1.4. Xử lý nền và truyền dữ liệu thời gian thực

- Hội thoại trợ lý AI dùng Server-Sent Events: kiểm tra quyền, cấu hình và hạn mức trước khi mở luồng, sau đó đẩy từng sự kiện công cụ, đề xuất và câu trả lời theo thời gian thực.
- Sinh lịch trình tự động chạy trên hàng đợi tin cậy của Redis do hai luồng nền xử lý và phát tiến độ trực tiếp về giao diện.
- Hai tác vụ định kỳ chạy mỗi phút để đánh dấu đề xuất hết hạn sau 30 phút và đưa lại vào hàng đợi các tác vụ sinh lịch trình bị treo.

## 4.2. Cài đặt Frontend

### 4.2.1. Công nghệ sử dụng

@table[T-FE]{Công nghệ sử dụng phía Frontend}{3.4,3.8,8.8}
| Thành phần | Công nghệ | Vai trò và lý do lựa chọn |
|---|---|---|
| Thư viện giao diện | React 19 | Tổ chức thành phần tái sử dụng cho lịch trình, bản đồ và trò chuyện AI. |
| Ngôn ngữ | TypeScript 5 | Kiểm tra kiểu tĩnh giúp phát hiện lỗi sớm và đồng bộ với API. |
| Công cụ dựng | Vite 6 | Máy chủ phát triển khởi động nhanh, đóng gói tối ưu khi triển khai. |
| Định tuyến | TanStack Router | Định tuyến theo cấu trúc tệp, bảo vệ trang yêu cầu đăng nhập và quản trị. |
| Dữ liệu máy chủ | TanStack Query, Axios | Lưu đệm, làm mới dữ liệu, tự gắn mã phiên và đăng xuất khi hết hiệu lực. |
| Giao diện & bản đồ | Tailwind CSS 4, Radix UI, Leaflet | Giao diện đáp ứng sáng/tối, chuẩn truy cập và hiển thị bản đồ tuyến đường OSM. |
| Kiểm thử | Vitest | Kiểm thử đơn vị cho các hàm xử lý dữ liệu và luồng sự kiện trò chuyện. |

### 4.2.2. Mô hình kiến trúc Frontend

- Lớp giao diện (Components): hiển thị các trang, thẻ lịch trình, hộp thoại, bản đồ Leaflet đánh dấu tọa độ từng hoạt động và phản hồi trạng thái tải hoặc lỗi.
- Lớp định tuyến và xác thực: bảo vệ đường dẫn cần đăng nhập, phân quyền quản trị và lưu trạng thái phiên làm việc.
- Lớp truy vấn và lưu đệm: quản lý bộ nhớ đệm dữ liệu máy chủ qua TanStack Query và tự động cập nhật sau khi thao tác.
- Lớp kết nối API: thực hiện gọi HTTP chuẩn JSON, truyền định danh chuỗi có tiền tố và đọc luồng sự kiện thời gian thực từ máy chủ.

@fig{DGM-ARC-003-frontend}{Mô hình kiến trúc Frontend}

## 4.3. Cài đặt tác tử AI

- Điều phối qua cổng 9router: máy chủ kết nối tới 9router bằng chuẩn OpenAI; nếu mô hình ưu tiên gặp lỗi tạm thời, hệ thống thử lại và chuyển sang mô hình dự phòng trong cấu hình.
- Vòng lặp tự kiểm soát: ứng dụng tự điều hành vòng lặp gọi công cụ (tối đa 8 vòng và 60 giây), chặn gọi lặp, cắt ngắn kết quả dài và ghi nhật ký toàn bộ lượt thực thi.
- Đề xuất an toàn và hoàn tác: kiểm tra hợp lệ từng thao tác, tính chênh lệch chi phí, lưu dấu vân tay nội dung để khi hoàn tác (trong 10 phút) không ghi đè chỉnh sửa thủ công của người dùng.
- Kiểm chứng địa điểm: mọi hoạt động trong lịch trình sinh tự động phải khớp với địa điểm thực đã thu thập hoặc có độ tương đồng tên tối thiểu 50%.
- Kiểm soát giới hạn vượt ngân sách: khi sinh lịch trình tự động cho chuyến đi có thiết lập ngân sách mục tiêu, hệ thống gắn chỉ dẫn ràng buộc vào lời nhắc AI và hậu xử lý cân chỉnh dự toán để tổng ước tính không vượt quá giới hạn cho phép (với đơn vị VND chỉ cho phép vượt tối đa từ 1 đến 3 triệu VND, tự động điều chỉnh giảm các khoản chi phí cao mà vẫn giữ nguyên các hoạt động miễn phí 0 đồng).

@fig{DGM-ARC-004-tac-tu-ai}{Vòng lặp xử lý của tác tử AI}

@table[T-TOOLS]{Các nhóm công cụ nghiệp vụ của trợ lý AI}{3.8,12.2}
| Nhóm công cụ | Chức năng chi tiết cung cấp cho mô hình AI |
|---|---|
| Đọc dữ liệu chuyến đi | Truy xuất chi tiết chuyến đi, lịch trình hiện tại, sở thích và hồ sơ đoàn đi, danh sách địa điểm đã lưu, tổng hợp ngân sách, dự báo thời tiết và tra cứu kho tri thức điểm đến. |
| Tra cứu địa điểm | Tìm kiếm địa điểm thực qua Google Places kèm bộ nhớ đệm, tự động loại bỏ các địa điểm người dùng đã đánh dấu không thích trong hệ thống và tính khoảng cách di chuyển giữa hai tọa độ. |
| Đề xuất chỉnh sửa lịch trình | Đóng gói đề xuất thêm, sửa, xóa hoặc sắp xếp lại hoạt động theo ngày kèm ước tính chi phí; tối ưu thứ tự di chuyển trong ngày theo thuật toán láng giềng gần nhất và 2-opt. |
| Gợi ý chuẩn bị hành lý | Phân tích thời lượng, cơ cấu thành viên và thời tiết điểm đến để gợi ý bổ sung các mục hành lý và việc cần chuẩn bị. |

## 4.4. Triển khai hệ thống

- Đóng gói bằng Docker Compose gồm bốn vùng chứa dịch vụ: Backend (Java 21, quyền tối thiểu), PostgreSQL 16, Redis 7.4 và MinIO (lưu trữ đối tượng chuẩn S3 mở cổng 9000 S3 API và 9001 Web Console); hỗ trợ xuất tệp lịch chuẩn iCalendar [4].
- Cơ chế quản lý và phân phối hình ảnh MinIO: Ảnh người dùng (avatar), ảnh bài viết cộng đồng (posts) và ảnh địa điểm được lưu trữ trong CSDL dưới dạng đường dẫn đối tượng (object path, ví dụ `users/USER0000001/avatar.jpg`, `posts/POST0000001/cover.jpg`). Backend cung cấp endpoint phát luồng `/api/files/view?path=...` kèm chính sách bộ đệm HTTP `Cache-Control` 24 giờ và bộ đệm dự phòng nội bộ an toàn.
- Giao diện Frontend được dựng thành tệp tĩnh và phục vụ độc lập với Backend.
- Quy trình tích hợp liên tục trên GitHub Actions tự động biên dịch, chạy kiểm thử Backend và kiểm tra kiểu, quy tắc mã, kiểm thử Frontend trên hai phiên bản môi trường Node.

@fig{DGM-ARC-005-trien-khai}{Mô hình triển khai hệ thống}

## 4.5. Giao diện chương trình

### 4.5.1. Phía người dùng

@fig{SHOT-001-dang-nhap}{Giao diện màn hình "Đăng nhập"}

@fig{SHOT-002-dang-ky}{Giao diện màn hình "Đăng ký"}

@fig{SHOT-003-trang-chu}{Giao diện trang chủ "Kế hoạch du lịch"}

@fig{SHOT-004-tao-chuyen-di}{Giao diện hộp thoại "Lập kế hoạch chuyến đi mới"}

@fig{SHOT-005-lich-trinh}{Giao diện "Lịch trình chi tiết" kèm bản đồ trong ngày}

@fig{SHOT-006-sinh-lich-trinh}{Giao diện theo dõi tiến độ sinh lịch trình bằng AI}

@fig{SHOT-007-tro-ly-ai}{Giao diện "Trợ lý AI" và thẻ đề xuất thay đổi}

@fig{SHOT-008-ngan-sach}{Giao diện "Ngân sách & Chi tiêu"}

@fig{SHOT-009-checklist}{Giao diện "Checklist chuẩn bị" và gợi ý}

@fig{SHOT-010-dia-diem}{Giao diện "Khám phá địa điểm"}

@fig{SHOT-011-cong-dong}{Giao diện "Cộng đồng & Review"}

### 4.5.2. Phía quản trị viên

@fig{SHOT-012-quan-tri-nguoi-dung}{Giao diện "Quản trị hệ thống" – quản lý người dùng}

@fig{SHOT-013-quan-tri-tri-thuc}{Giao diện "Quản trị hệ thống" – quản lý tri thức điểm đến}

@fig{SHOT-014-quan-tri-thong-ke}{Giao diện "Quản trị hệ thống" – thống kê sử dụng AI}
