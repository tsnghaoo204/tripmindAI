# CHƯƠNG 3. THIẾT KẾ HỆ THỐNG TRIPMIND

Thiết kế phần mềm là giai đoạn chuyển các yêu cầu chức năng và phi chức năng đã xác định ở chương trước thành các mô hình kỹ thuật chi tiết về cấu trúc dữ liệu, thành phần xử lý và các luồng tương tác. Chương này trình bày toàn diện thiết kế hệ thống hỗ trợ lập lịch trình du lịch thông minh TripMind, bao gồm kiến trúc tổng thể, thiết kế Backend với cơ sở dữ liệu quan hệ, các bảng dữ liệu chính, thiết kế chi tiết 7 chức năng cốt lõi bằng các biểu đồ hoạt động, biểu đồ tuần tự chia theo phân đoạn logic và biểu đồ lớp phân tích, cùng thiết kế Frontend với các nguyên tắc giao diện và màn hình hiển thị trực quan.

## 3.1. Thiết kế kiến trúc hệ thống

Hệ thống TripMind được xây dựng theo mô hình kiến trúc phân tầng Client – Server hiện đại. Phía máy khách là ứng dụng web đơn trang phát triển bằng React 18, TypeScript, TailwindCSS và Shadcn UI. Phía máy chủ là ứng dụng Spring Boot 3.4 trên nền tảng Java 21, được tổ chức phân lớp chặt chẽ theo mô hình Model – View – Controller mở rộng: tầng Điều khiển REST Controller, tầng Nghiệp vụ Service, tầng Tác tử AI và tầng Truy cập Dữ liệu JPA Repository.

Giao tiếp giữa Client và Server được thực hiện chủ yếu thông qua chuẩn RESTful API với định dạng trao đổi dữ liệu chuẩn JSON qua giao thức HTTPS bảo mật. Riêng đối với các tác vụ yêu cầu phản hồi theo thời gian thực hoặc tốn nhiều thời gian xử lý như hội thoại trực tiếp với trợ lý ảo AI hay luồng sinh toàn bộ lịch trình chuyến đi chạy nền, hệ thống sử dụng cơ chế Server-Sent Events để truyền phát liên tục các gói dữ liệu từ máy chủ về trình duyệt, mang lại trải nghiệm tương tác mượt mà cho người dùng.

@fig{DGM-ARC-001-tong-the}{Kiến trúc tổng thể hệ thống TripMind}

Cấu trúc và chức năng cụ thể của các thành phần trong hệ thống được tổng hợp trong Bảng {tab:T-ARCH}.

@table[T-ARCH]{Các thành phần kiến trúc của hệ thống TripMind}{3.5,12.5}
| Thành phần | Mô tả chức năng kỹ thuật |
|---|---|
| Frontend Client | Giao diện tương tác người dùng xây dựng bằng React và Vite, quản lý trạng thái luồng bằng TanStack Query, định tuyến trang, lưu trữ token JWT và kết nối luồng SSE từ máy chủ. |
| Security & Interceptor | Bộ lọc bảo mật xác thực JWT, kiểm tra phiên bản token, giới hạn tần suất yêu cầu Rate Limit, ngăn chặn tấn công giả mạo và phân quyền theo vai trò. |
| REST Controller | Tiếp nhận yêu cầu HTTP/HTTPS, kiểm thực dữ liệu đầu vào Bean Validation, giải mã thông tin phiên người dùng và chuyển giao cho tầng dịch vụ nghiệp vụ. |
| Business Services | Thực hiện toàn bộ quy tắc nghiệp vụ: quản lý chuyến đi, sắp xếp thứ tự hoạt động, đối chiếu số dư ngân sách, sinh gợi ý chuẩn bị hành lý và tích hợp thời tiết. |
| AI Agent Orchestrator | Điều phối tác tử trí tuệ nhân tạo, điều hành vòng lặp gọi công cụ, xác thực đề xuất lịch trình và tích hợp cổng dịch vụ LLM. |
| Data Access Repositories | Tầng giao tiếp cơ sở dữ liệu dựa trên Spring Data JPA và Hibernate, thực hiện ánh xạ đối tượng – quan hệ ORM và quản lý giao dịch dữ liệu chuẩn ACID. |
| PostgreSQL Database | Hệ quản trị cơ sở dữ liệu quan hệ lưu trữ toàn bộ dữ liệu nghiệp vụ, hỗ trợ kiểu dữ liệu JSONB cho các cấu trúc động và các ràng buộc toàn vẹn quan hệ. |
| Redis In-Memory Cache | Bộ nhớ đệm tốc độ cao phục vụ đếm giới hạn tần suất đăng nhập sai và gọi API, lưu tạm thông tin thời tiết, kết quả tra cứu địa điểm và điều phối hàng đợi tác vụ nền. |
| External API Services | Các dịch vụ tích hợp bên ngoài: OpenAI LLM Gateway, Google Places API tìm kiếm địa danh, Google Time Zone và Open-Meteo API dự báo thời tiết. |

Hệ thống tuân thủ ba nguyên tắc thiết kế kỹ thuật xuyên suốt: kiểm soát quyền sở hữu nghiêm ngặt bằng cách phản hồi mã HTTP 404 Not Found khi truy cập trái phép nhằm che giấu dữ liệu; tách biệt lời gọi dịch vụ ngoài như LLM, Google Places, Open-Meteo khỏi giao dịch cơ sở dữ liệu để tránh chiếm giữ kết nối; và áp dụng cơ chế đề xuất an toàn, chỉ cập nhật dữ liệu lịch trình khi người dùng chủ động phê duyệt đề xuất từ bảng `ai_proposals`.

## 3.2. Thiết kế Backend

### 3.2.1. Thiết kế cơ sở dữ liệu

#### 3.2.1.1. Yêu cầu dữ liệu

Hệ thống cơ sở dữ liệu TripMind được thiết kế đáp ứng 5 nhóm yêu cầu dữ liệu cốt lõi: quản lý định danh người dùng và hồ sơ sở thích cá nhân hóa; lưu trữ cấu trúc hành trình đa cấp gồm chuyến đi, ngày và hoạt động; duy trì phiên hội thoại AI, nhật ký gọi công cụ và đề xuất điều chỉnh lịch trình dạng JSONB; theo dõi dự toán ngân sách, chi tiêu thực tế và danh sách chuẩn bị hành lý; lưu trữ bài viết cảm nhận, hình ảnh chia sẻ cộng đồng và kho tri thức điểm đến đã qua thẩm định.

#### 3.2.1.2. Biểu đồ quan hệ thực thể (ERD)

Mối quan hệ liên kết giữa các thực thể cốt lõi trong toàn bộ hệ thống TripMind được mô tả tổng quan trên Biểu đồ quan hệ thực thể ERD tại Hình {fig:DGM-ERD-001-tong-the}.

@fig{DGM-ERD-001-tong-the}{Biểu đồ quan hệ thực thể (ERD) tổng thể hệ thống TripMind}

Toàn bộ các bảng trong hệ thống đều tuân thủ các quy tắc chuẩn hóa dữ liệu:
- Khóa chính `id` sử dụng kiểu số nguyên lớn tự tăng BIGSERIAL.
- Thời gian lưu trữ kèm thông tin múi giờ đầy đủ TIMESTAMPTZ để bảo đảm tính chính xác khi người dùng du lịch qua các múi giờ khác nhau.
- Giá trị tài chính và tiền tệ được lưu trữ dưới dạng số nguyên BIGINT theo đơn vị tiền tệ cơ sở để triệt tiêu hoàn toàn sai số làm tròn số thực.
- Các liên kết khóa ngoại được thiết lập chỉ mục chuyên biệt nhằm tối ưu hóa hiệu năng truy vấn liên kết bảng.

### 3.2.2. Các bảng dữ liệu chính

Dưới đây là cấu trúc chi tiết của 12 bảng dữ liệu trọng tâm phản ánh các nghiệp vụ cốt lõi của hệ thống TripMind.

#### 3.2.2.1. Bảng users - Tài khoản người dùng

Bảng `users` lưu trữ định danh tài khoản, thông tin đăng nhập và phân quyền của người dùng trong hệ thống.

@table[T-USERS]{Cấu trúc bảng users - Tài khoản người dùng}{1.2,3.3,3.0,1.8,6.7}
| STT | Tên trường | Kiểu dữ liệu | Khóa | Diễn giải và ràng buộc |
|---|---|---|---|---|
| 1 | id | BIGSERIAL | PK | Khóa chính tự tăng |
| 2 | email | VARCHAR(255) | UQ | Địa chỉ thư điện tử đăng nhập, duy nhất toàn hệ thống |
| 3 | password_hash | VARCHAR(72) | NN | Chuỗi mật khẩu đã được băm bảo mật bằng thuật toán BCrypt |
| 4 | name | VARCHAR(120) | NN | Họ và tên hiển thị của người dùng |
| 5 | role | VARCHAR(16) | NN | Vai trò người dùng trong hệ thống: USER, ADMIN |
| 6 | is_active | BOOLEAN | NN | Trạng thái hoạt động tài khoản, mặc định TRUE |
| 7 | token_version | INTEGER | NN | Phiên bản mã phiên JWT, tăng khi người dùng đăng xuất |
| 8 | created_at | TIMESTAMPTZ | NN | Thời điểm khởi tạo tài khoản |
| 9 | updated_at | TIMESTAMPTZ | NN | Thời điểm cập nhật thông tin tài khoản lần cuối |

#### 3.2.2.2. Bảng user_preferences - Sở thích du lịch

Bảng lưu trữ hồ sơ sở thích cá nhân hóa của người dùng, đóng vai trò làm ngữ cảnh mặc định cho các đề xuất của trí tuệ nhân tạo.

@table[T-USER-PREF]{Cấu trúc bảng user_preferences - Sở thích du lịch}{1.2,3.3,3.0,1.8,6.7}
| STT | Tên trường | Kiểu dữ liệu | Khóa | Diễn giải và ràng buộc |
|---|---|---|---|---|
| 1 | id | BIGSERIAL | PK | Khóa chính tự tăng |
| 2 | user_id | BIGINT | FK, UQ | Tham chiếu bảng users(id), quan hệ 1-1, ON DELETE CASCADE |
| 3 | travel_style | VARCHAR(16) | NN | Phong cách du lịch: BALANCED, RELAXED, FAST_PACED |
| 4 | budget_preference | VARCHAR(16) | NN | Định mức chi tiêu: ECONOMY, MODERATE, LUXURY |
| 5 | preferences_json | JSONB | NN | Cấu hình mở rộng dạng JSON gồm thói quen ăn uống và lưu trú |
| 6 | created_at | TIMESTAMPTZ | NN | Thời điểm khởi tạo cấu hình sở thích |
| 7 | updated_at | TIMESTAMPTZ | NN | Thời điểm cập nhật cấu hình lần cuối |

#### 3.2.2.3. Bảng destinations - Điểm đến du lịch

Lưu trữ danh sách các điểm đến du lịch đã được chuẩn hóa thông tin tọa độ và múi giờ.

@table[T-DESTINATIONS]{Cấu trúc bảng destinations - Điểm đến du lịch}{1.2,3.3,3.0,1.8,6.7}
| STT | Tên trường | Kiểu dữ liệu | Khóa | Diễn giải và ràng buộc |
|---|---|---|---|---|
| 1 | id | BIGSERIAL | PK | Khóa chính tự tăng |
| 2 | name | VARCHAR(160) | NN | Tên địa danh điểm đến tỉnh hoặc thành phố |
| 3 | country | VARCHAR(80) | NN | Quốc gia, mặc định Việt Nam |
| 4 | latitude | NUMERIC(10,7) | NN | Tọa độ vĩ độ địa lý trung tâm |
| 5 | longitude | NUMERIC(10,7) | NN | Tọa độ kinh độ địa lý trung tâm |
| 6 | timezone | VARCHAR(40) | NN | Múi giờ địa phương chuẩn IANA, ví dụ Asia/Ho_Chi_Minh |
| 7 | is_active | BOOLEAN | NN | Trạng thái hiển thị trong danh mục gợi ý nhanh |

#### 3.2.2.4. Bảng trips - Thông tin chuyến đi

Bảng quản lý thông tin tổng quan của từng chuyến đi do người dùng tạo lập.

@table[T-TRIPS]{Cấu trúc bảng trips - Thông tin chuyến đi}{1.2,3.3,3.0,1.8,6.7}
| STT | Tên trường | Kiểu dữ liệu | Khóa | Diễn giải và ràng buộc |
|---|---|---|---|---|
| 1 | id | BIGSERIAL | PK | Khóa chính tự tăng |
| 2 | user_id | BIGINT | FK | Khóa ngoại tham chiếu users(id), xác định chủ sở hữu |
| 3 | destination_id | BIGINT | FK | Khóa ngoại tham chiếu destinations(id) |
| 4 | title | VARCHAR(160) | NN | Tiêu đề chuyến đi do người dùng đặt hoặc AI khởi tạo |
| 5 | start_date | DATE | NN | Ngày bắt đầu hành trình |
| 6 | end_date | DATE | NN | Ngày kết thúc hành trình, ràng buộc end_date >= start_date |
| 7 | budget | BIGINT | NN | Ngân sách dự kiến cho chuyến đi, giá trị không âm |
| 8 | currency | CHAR(3) | NN | Mã tiền tệ quốc tế ISO-4217 gồm VND hoặc USD |
| 9 | travel_style | VARCHAR(16) | NN | Phong cách chuyến đi cụ thể được lựa chọn |
| 10 | group_profile | JSONB | - | Thông tin thành viên đoàn đi gồm người lớn, trẻ nhỏ và người cao tuổi |
| 11 | created_at | TIMESTAMPTZ | NN | Thời điểm khởi tạo chuyến đi |

#### 3.2.2.5. Bảng itinerary_days - Ngày trong lịch trình

Đại diện cho từng ngày cụ thể nằm trong khung thời gian của một chuyến đi.

@table[T-DAYS]{Cấu trúc bảng itinerary_days - Ngày trong lịch trình}{1.2,3.3,3.0,1.8,6.7}
| STT | Tên trường | Kiểu dữ liệu | Khóa | Diễn giải và ràng buộc |
|---|---|---|---|---|
| 1 | id | BIGSERIAL | PK | Khóa chính tự tăng |
| 2 | trip_id | BIGINT | FK | Khóa ngoại tham chiếu trips(id), ON DELETE CASCADE |
| 3 | day_number | SMALLINT | NN | Thứ tự ngày trong hành trình bắt đầu từ 1, duy nhất theo chuyến |
| 4 | date | DATE | NN | Ngày dương lịch tương ứng của ngày hành trình |
| 5 | note | TEXT | - | Ghi chú tổng quát về kế hoạch hoặc thời tiết trong ngày |
| 6 | created_at | TIMESTAMPTZ | NN | Thời điểm tạo bản ghi ngày |

#### 3.2.2.6. Bảng activities - Hoạt động lịch trình

Lưu trữ thông tin chi tiết các hoạt động tham quan, ăn uống, di chuyển được bố trí trong từng ngày.

@table[T-ACTIVITIES]{Cấu trúc bảng activities - Hoạt động lịch trình}{1.2,3.3,3.0,1.8,6.7}
| STT | Tên trường | Kiểu dữ liệu | Khóa | Diễn giải và ràng buộc |
|---|---|---|---|---|
| 1 | id | BIGSERIAL | PK | Khóa chính tự tăng |
| 2 | itinerary_day_id | BIGINT | FK | Khóa ngoại tham chiếu itinerary_days(id), ON DELETE CASCADE |
| 3 | place_id | BIGINT | FK | Tham chiếu places(id), cho phép NULL khi nhập địa điểm tự do |
| 4 | title | VARCHAR(200) | NN | Tên hoặc mô tả ngắn gọn hoạt động |
| 5 | activity_type | VARCHAR(24) | NN | Phân loại hoạt động: SIGHTSEEING, DINING, STAY, TRANSIT |
| 6 | start_time | TIME | - | Khung giờ bắt đầu dự kiến |
| 7 | end_time | TIME | - | Khung giờ kết thúc dự kiến |
| 8 | estimated_cost | BIGINT | NN | Chi phí ước tính cho hoạt động, mặc định 0 |
| 9 | order_index | SMALLINT | NN | Thứ tự sắp xếp hoạt động trong ngày |
| 10 | is_completed | BOOLEAN | NN | Trạng thái người dùng đã hoàn thành hoạt động thực tế |

#### 3.2.2.7. Bảng places - Địa điểm du lịch

Bảng chứa các địa điểm du lịch, nhà hàng, khách sạn đã được xác thực từ dịch vụ ngoài hoặc do hệ thống quản lý.

@table[T-PLACES]{Cấu trúc bảng places - Địa điểm du lịch}{1.2,3.3,3.0,1.8,6.7}
| STT | Tên trường | Kiểu dữ liệu | Khóa | Diễn giải và ràng buộc |
|---|---|---|---|---|
| 1 | id | BIGSERIAL | PK | Khóa chính tự tăng |
| 2 | provider | VARCHAR(24) | NN | Nguồn cung cấp dữ liệu: GOOGLE_PLACES, INTERNAL |
| 3 | external_id | VARCHAR(255) | NN | Mã định danh từ dịch vụ bên ngoài, duy nhất theo provider |
| 4 | name | VARCHAR(255) | NN | Tên địa điểm, điểm tham quan, hàng quán |
| 5 | address | VARCHAR(255) | - | Địa chỉ đường phố chi tiết |
| 6 | latitude | NUMERIC(10,7) | NN | Vĩ độ địa lý chính xác phục vụ định vị bản đồ |
| 7 | longitude | NUMERIC(10,7) | NN | Kinh độ địa lý chính xác |
| 8 | category | VARCHAR(64) | NN | Nhóm danh mục: RESTAURANT, ATTRACTION, HOTEL |
| 9 | rating | NUMERIC(2,1) | - | Điểm số đánh giá chất lượng theo thang điểm 1.0 đến 5.0 |

#### 3.2.2.8. Bảng trip_expenses - Khoản chi tiêu

Quản lý các khoản chi tiêu thực tế phát sinh trong suốt chuyến đi nhằm giúp người dùng kiểm soát ngân sách.

@table[T-EXPENSES]{Cấu trúc bảng trip_expenses - Khoản chi tiêu}{1.2,3.3,3.0,1.8,6.7}
| STT | Tên trường | Kiểu dữ liệu | Khóa | Diễn giải và ràng buộc |
|---|---|---|---|---|
| 1 | id | BIGSERIAL | PK | Khóa chính tự tăng |
| 2 | trip_id | BIGINT | FK | Khóa ngoại tham chiếu trips(id), ON DELETE CASCADE |
| 3 | category | VARCHAR(16) | NN | Phân loại chi tiêu: FOOD, TRANSPORT, STAY, TICKET, OTHER |
| 4 | amount | BIGINT | NN | Số tiền thực tế đã chi trả, ràng buộc >= 0 |
| 5 | currency | CHAR(3) | NN | Đơn vị tiền tệ khớp đơn vị tiền tệ chuyến đi |
| 6 | expense_date | DATE | NN | Ngày ghi nhận phát sinh khoản chi |
| 7 | note | VARCHAR(200) | - | Diễn giải nội dung cụ thể của khoản chi |
| 8 | created_at | TIMESTAMPTZ | NN | Thời điểm nhập dữ liệu chi tiêu |

#### 3.2.2.9. Bảng trip_checklist_items - Chuẩn bị hành lý

Lưu trữ danh sách đồ đạc cần mang và các công việc cần hoàn thành trước hoặc trong chuyến đi.

@table[T-CHECKLIST]{Cấu trúc bảng trip_checklist_items - Chuẩn bị hành lý}{1.2,3.3,3.0,1.8,6.7}
| STT | Tên trường | Kiểu dữ liệu | Khóa | Diễn giải và ràng buộc |
|---|---|---|---|---|
| 1 | id | BIGSERIAL | PK | Khóa chính tự tăng |
| 2 | trip_id | BIGINT | FK | Khóa ngoại tham chiếu trips(id), ON DELETE CASCADE |
| 3 | title | VARCHAR(120) | NN | Tên đồ dùng hoặc nội dung công việc cần làm |
| 4 | category | VARCHAR(16) | NN | Danh mục chuẩn bị: CLOTHING, DOCUMENT, MEDICINE, GEAR |
| 5 | is_done | BOOLEAN | NN | Đánh dấu trạng thái đã hoàn thành chuẩn bị |
| 6 | source | VARCHAR(16) | NN | Nguồn gốc hạng mục: USER (nhập thủ công), SUGGESTED, AI |

#### 3.2.2.10. Bảng conversations - Phiên trò chuyện AI

Quản lý các phiên hội thoại tương tác giữa người dùng và tác tử thông minh xoay quanh một chuyến đi cụ thể.

@table[T-CONVERSATIONS]{Cấu trúc bảng conversations - Phiên trò chuyện AI}{1.2,3.3,3.0,1.8,6.7}
| STT | Tên trường | Kiểu dữ liệu | Khóa | Diễn giải và ràng buộc |
|---|---|---|---|---|
| 1 | id | BIGSERIAL | PK | Khóa chính tự tăng |
| 2 | trip_id | BIGINT | FK | Khóa ngoại tham chiếu trips(id), ON DELETE CASCADE |
| 3 | user_id | BIGINT | FK | Khóa ngoại tham chiếu users(id), người thực hiện hội thoại |
| 4 | title | VARCHAR(160) | NN | Tiêu đề cuộc trò chuyện khởi tạo từ câu hỏi đầu tiên |
| 5 | created_at | TIMESTAMPTZ | NN | Thời điểm tạo phiên hội thoại |
| 6 | updated_at | TIMESTAMPTZ | NN | Thời điểm phát sinh tin nhắn mới nhất |

#### 3.2.2.11. Bảng messages - Tin nhắn hội thoại

Lưu trữ chi tiết từng phát ngôn trong phiên trao đổi giữa người dùng và tác tử AI.

@table[T-MESSAGES]{Cấu trúc bảng messages - Tin nhắn hội thoại}{1.2,3.3,3.0,1.8,6.7}
| STT | Tên trường | Kiểu dữ liệu | Khóa | Diễn giải và ràng buộc |
|---|---|---|---|---|
| 1 | id | BIGSERIAL | PK | Khóa chính tự tăng |
| 2 | conversation_id | BIGINT | FK | Khóa ngoại tham chiếu conversations(id), ON DELETE CASCADE |
| 3 | role | VARCHAR(16) | NN | Vai trò người phát ngôn: USER, ASSISTANT, TOOL |
| 4 | content | TEXT | NN | Nội dung văn bản chi tiết của tin nhắn |
| 5 | token_count | INTEGER | NN | Số lượng token tiêu thụ, dùng để theo dõi hạn ngạch sử dụng |
| 6 | created_at | TIMESTAMPTZ | NN | Thời điểm tin nhắn được ghi nhận |

#### 3.2.2.12. Bảng ai_proposals - Đề xuất thay đổi lịch trình

Lưu trữ các phương án điều chỉnh lịch trình do AI đề xuất để người dùng xem xét, phê duyệt hoặc hoàn tác.

@table[T-PROPOSALS]{Cấu trúc bảng ai_proposals - Đề xuất thay đổi lịch trình}{1.2,3.3,3.0,1.8,6.7}
| STT | Tên trường | Kiểu dữ liệu | Khóa | Diễn giải và ràng buộc |
|---|---|---|---|---|
| 1 | id | BIGSERIAL | PK | Khóa chính tự tăng |
| 2 | trip_id | BIGINT | FK | Khóa ngoại tham chiếu trips(id), ON DELETE CASCADE |
| 3 | conversation_id | BIGINT | FK | Khóa ngoại tham chiếu conversations(id) |
| 4 | status | VARCHAR(16) | NN | Trạng thái: PENDING, APPLIED, REJECTED, EXPIRED, UNDONE |
| 5 | changes_json | JSONB | NN | Danh sách cấu trúc các thay đổi thao tác thêm, sửa hoặc xóa hoạt động |
| 6 | cost_delta | BIGINT | NN | Mức chênh lệch chi phí phát sinh nếu áp dụng đề xuất |
| 7 | expires_at | TIMESTAMPTZ | NN | Thời điểm hết hạn hiệu lực của đề xuất |
| 8 | created_at | TIMESTAMPTZ | NN | Thời điểm AI khởi tạo bản ghi đề xuất |

### 3.2.3. Thiết kế các chức năng hệ thống

Hệ thống TripMind tập trung thiết kế chi tiết 7 chức năng cốt lõi phản ánh toàn bộ quy trình nghiệp vụ từ xác thực người dùng, quản lý hành trình, tương tác AI đến chia sẻ cộng đồng và quản trị tri thức. Mỗi chức năng được trình bày gồm biểu đồ hoạt động thể hiện tiến trình xử lý, biểu đồ tuần tự mô tả các thông điệp tương tác trực tiếp theo mô hình Boundary – Controller – Entity, và biểu đồ lớp phân tích tương ứng.

#### 3.2.3.1. Chức năng "Xác thực người dùng"

Chức năng xác thực đảm bảo an toàn truy cập cho toàn bộ hệ thống:
- Khi người dùng mới thực hiện đăng ký tài khoản, người dùng nhập họ tên, địa chỉ email, mật khẩu trên giao diện và nhấn nút "Đăng ký tài khoản". Giao diện gửi yêu cầu tới phương thức `register()` của `AuthController`. Bộ điều khiển kiểm tra cú pháp, gọi hàm `timTheoEmail()` trên thực thể `USERS`. Nếu hợp lệ, mật khẩu được băm bảo mật bằng thuật toán BCrypt qua hàm `bamMatKhauBCrypt()` và lưu tài khoản vào cơ sở dữ liệu qua `taoNguoiDung()`, sau đó trả về thông báo thành công để chuyển người dùng sang giao diện đăng nhập.
- Khi đăng nhập, người dùng nhập email, mật khẩu và nhấn nút "Đăng nhập". Phương thức `login()` của `AuthController` kiểm tra tần suất thử sai trên bộ đệm Redis qua `kiemTraSoLanDangNhapSai()`, đối chiếu thông tin tài khoản qua `timTheoEmail()` và `doiChieuMatKhau()`. Khi thông tin chính xác, bộ điều khiển gọi `taoTokenJWT()` cấp phát mã phiên truy cập, giao diện lưu trạng thái phiên và chuyển hướng người dùng tới màn hình quản lý chuyến đi.

@fig{DGM-ACT-001-xac-thuc}{Biểu đồ hoạt động chức năng "Xác thực người dùng"}

Biểu đồ tuần tự mô tả chi tiết tương tác giữa người dùng, giao diện xác thực, bộ điều khiển AuthController và thực thể USERS:

@fig{DGM-SEQ-001-xac-thuc}{Biểu đồ tuần tự chức năng "Xác thực người dùng"}

Cấu trúc các lớp tham gia xử lý chức năng xác thực người dùng được mô tả trong Biểu đồ lớp phân tích Hình {fig:DGM-CLS-001-xac-thuc}.

@fig{DGM-CLS-001-xac-thuc}{Biểu đồ lớp phân tích chức năng "Xác thực người dùng"}

#### 3.2.3.2. Chức năng "Tạo chuyến đi"

Chức năng tạo chuyến đi hỗ trợ khởi tạo kế hoạch du lịch nhanh chóng:
- Người dùng nhập câu văn bản mô tả tự do và nhấn nút "Phân tích & Điền". Giao diện gửi câu mô tả tới phương thức `parsePrompt()` của `TripController`. Bộ điều khiển kiểm tra hạn mức sử dụng qua `kiemTraHanMucAI()`, gửi yêu cầu bóc tách thực thể tới mô hình ngôn ngữ lớn qua `goiLlmBocTachThucThe()` để tự động trích xuất điểm đến, khung thời gian, mức ngân sách và phong cách chuyến đi, sau đó điền sẵn các trường thông tin lên biểu mẫu.
- Người dùng kiểm tra, tinh chỉnh dữ liệu và nhấn nút "Khởi tạo chuyến đi". Giao diện gọi phương thức `createTrip()` của `TripController`. Bộ điều khiển tra cứu điểm đến từ thực thể `DESTINATIONS` qua `timKiemDiemDenTheoId()`, kiểm tra tính hợp lệ của ngày khởi hành và ngày kết thúc, lưu bản ghi chuyến đi vào thực thể `TRIPS` qua `luuChuyenDi()`, đồng thời tự động khởi tạo danh sách các ngày hành trình trong thực thể `ITINERARY_DAYS` qua `khoiTaoDanhSachNgayLichTrinh()` trước khi phản hồi thành công về giao diện.

@fig{DGM-ACT-002-tao-chuyen-di}{Biểu đồ hoạt động chức năng "Tạo chuyến đi"}

Biểu đồ tuần tự thể hiện quy trình phân tích ngôn ngữ tự nhiên và tạo lập chuyến đi:

@fig{DGM-SEQ-002-tao-chuyen-di}{Biểu đồ tuần tự chức năng "Tạo chuyến đi"}

Biểu đồ lớp phân tích tương ứng cho chức năng tạo chuyến đi được thể hiện tại Hình {fig:DGM-CLS-002-tao-chuyen-di}.

@fig{DGM-CLS-002-tao-chuyen-di}{Biểu đồ lớp phân tích chức năng "Tạo chuyến đi"}

#### 3.2.3.3. Chức năng "Thêm hoạt động vào lịch trình"

Người dùng có thể chủ động bổ sung các hoạt động tham quan, ăn uống hoặc lưu trú vào từng ngày lịch trình:
- Người dùng chọn ngày hành trình, nhấn nút "Thêm hoạt động" và nhập từ khóa tìm kiếm. Giao diện gọi hàm `searchPlaces()` của `ItineraryController` để truy vấn danh mục địa điểm từ thực thể `PLACES` qua hàm `timTheoTenVaDanhMuc()`, kết quả gợi ý được trả về và hiển thị trực quan trên giao diện.
- Người dùng chọn địa điểm mong muốn, thiết lập khung giờ và chi phí dự kiến, sau đó nhấn nút "Thêm vào ngày". Giao diện gửi dữ liệu tới phương thức `addActivity()` của `ItineraryController`. Bộ điều khiển xác thực quyền sở hữu ngày qua thực thể `ITINERARY_DAYS`, kiểm tra tính hợp lệ của khung giờ, xác định thứ tự sắp xếp qua `layDanhSachHoatDongTrongNgay()`, và lưu bản ghi hoạt động mới vào thực thể `ACTIVITIES` qua hàm `luuHoatDongMoi()`. Dòng thời gian lịch trình của ngày được cập nhật ngay lập tức.

@fig{DGM-ACT-003-them-hoat-dong}{Biểu đồ hoạt động chức năng "Thêm hoạt động vào lịch trình"}

Biểu đồ tuần tự mô tả quy trình tìm kiếm địa điểm và lưu hoạt động vào lịch trình:

@fig{DGM-SEQ-003-them-hoat-dong}{Biểu đồ tuần tự chức năng "Thêm hoạt động vào lịch trình"}

Cấu trúc các lớp tham gia chức năng thêm hoạt động vào lịch trình được mô tả tại Hình {fig:DGM-CLS-003-them-hoat-dong}.

@fig{DGM-CLS-003-them-hoat-dong}{Biểu đồ lớp phân tích chức năng "Thêm hoạt động vào lịch trình"}

#### 3.2.3.4. Chức năng "Sinh lịch trình tự động bằng AI"

Tính năng sinh lịch trình tự động hỗ trợ người dùng thiết kế toàn diện chuyến đi bằng trí tuệ nhân tạo:
- Người dùng nhấn nút "Sinh lịch trình AI" trên giao diện chuyến đi. Giao diện gửi yêu cầu tới phương thức `generateItinerary()` của `AiTripPlannerController`. Bộ điều khiển kiểm tra quyền sở hữu và hạn ngạch tài khoản, khởi tạo tác vụ nền qua `khoiTaoTacVuSinhLichTrinhNen()` và phản hồi mã tiến trình về cho giao diện. Giao diện lập tức mở kết nối Server-Sent Events qua hàm `streamGenerationStatus()` để theo dõi trạng thái xử lý theo thời gian thực.
- Trong tiến trình nền, bộ điều khiển tra cứu tri thức bản địa từ thực thể `DESTINATION_KNOWLEDGE` qua `layTriThucDiemDen()`, tổng hợp thông tin dự báo thời tiết và gửi prompt tới mô hình ngôn ngữ lớn qua `tongHopNguCanhVaGoiLLM()`. Dữ liệu phản hồi được kiểm chứng tính chân thực của địa điểm qua `kiemChungDiaDiemThucTe()`, truy xuất danh sách ngày từ `ITINERARY_DAYS`, và lưu đồng loạt các hoạt động vào thực thể `ACTIVITIES` qua `luuToanBoHoatDong()`. Kết quả hoàn tất được truyền phát qua luồng Server-Sent Events để hiển thị toàn bộ lịch trình lên màn hình người dùng.

@fig{DGM-ACT-004-sinh-lich-trinh}{Biểu đồ hoạt động chức năng "Sinh lịch trình tự động bằng AI"}

Biểu đồ tuần tự mô tả quy trình tiếp nhận tác vụ nền, sinh lịch trình AI và truyền phát dữ liệu qua Server-Sent Events:

@fig{DGM-SEQ-004-sinh-lich-trinh}{Biểu đồ tuần tự chức năng "Sinh lịch trình tự động bằng AI"}

Biểu đồ lớp phân tích của chức năng sinh lịch trình AI được minh họa tại Hình {fig:DGM-CLS-004-sinh-lich-trinh}.

@fig{DGM-CLS-004-sinh-lich-trinh}{Biểu đồ lớp phân tích chức năng "Sinh lịch trình tự động bằng AI"}

#### 3.2.3.5. Chức năng "Trò chuyện với trợ lý AI và áp dụng đề xuất"

Người dùng có thể tương tác trực tiếp với trợ lý thông minh để điều chỉnh và tối ưu hóa lịch trình:
- Người dùng nhập yêu cầu điều chỉnh lịch trình vào ô trò chuyện và nhấn nút "Gửi". Giao diện gọi phương thức `chat()` của `AiChatAssistantController`. Bộ điều khiển lưu tin nhắn người dùng vào thực thể `MESSAGES` qua hàm `luuTinNhanNguoiDung()`, kích hoạt vòng lặp thực thi công cụ qua `thucThiVongLapCongCuLLM()`. Khi mô hình ngôn ngữ đề xuất phương án thay đổi, bộ điều khiển khởi tạo bản ghi đề xuất vào thực thể `AI_PROPOSALS` qua `taoDeXuatThayDoi()`, lưu câu trả lời vào `MESSAGES` và trả về giao diện dưới dạng thẻ đề xuất trực quan.
- Người dùng kiểm tra chi tiết các thay đổi và mức chênh lệch ngân sách trên thẻ, sau đó nhấn nút "Áp dụng". Giao diện gửi yêu cầu tới phương thức `apply()` của `AiChatAssistantController`. Bộ điều khiển cập nhật trạng thái đề xuất thành APPLIED trong thực thể `AI_PROPOSALS`, đồng thời thực hiện cập nhật danh sách hoạt động tương ứng trong thực thể `ACTIVITIES` qua `capNhatLichTrinhChuyenDi()`, mang lại sự an toàn và minh bạch tuyệt đối cho dữ liệu lịch trình của người dùng.

@fig{DGM-ACT-005-tro-ly-ai}{Biểu đồ hoạt động chức năng "Trò chuyện với trợ lý AI và áp dụng đề xuất"}

Biểu đồ tuần tự mô tả tương tác hội thoại, sinh đề xuất và quy trình phê duyệt áp dụng thay đổi lịch trình:

@fig{DGM-SEQ-005-tro-ly-ai}{Biểu đồ tuần tự chức năng "Trò chuyện với trợ lý AI và áp dụng đề xuất"}

Biểu đồ lớp phân tích chức năng trợ lý AI được thể hiện tại Hình {fig:DGM-CLS-005-tro-ly-ai}.

@fig{DGM-CLS-005-tro-ly-ai}{Biểu đồ lớp phân tích chức năng "Trò chuyện với trợ lý AI và áp dụng đề xuất"}

#### 3.2.3.6. Chức năng "Chia sẻ bài viết cộng đồng"

Người dùng chia sẻ kinh nghiệm và bài học thực tế từ các chuyến đi đã hoàn thành:
- Tại giao diện cộng đồng, người dùng chọn chuyến đi đã kết thúc và nhấn nút "AI soạn nội dung". Giao diện gửi yêu cầu tới phương thức `generateTripRecap()` của `CommunityPostController`. Bộ điều khiển trích xuất lịch trình và chi phí thực tế từ thực thể `TRIPS` qua `layThongTinChiTietChuyenDi()`, tự động tổng hợp tiêu đề và nội dung bài viết đánh giá qua `sinhNoiDungReview()` rồi điền sẵn lên khung soạn thảo.
- Người dùng chỉnh sửa nội dung, đính kèm hình ảnh và nhấn nút "Đăng bài". Giao diện gọi phương thức `createPost()` của `CommunityPostController`. Bộ điều khiển kiểm tra tính hợp lệ và từ ngữ cấm qua `kiemTraDinhDangVaTuCam()`, lưu bài viết mới vào thực thể `BLOG_POSTS` qua hàm `luuBaiVietMoi()`, và phản hồi thông báo xuất bản thành công lên bảng tin cộng đồng.

@fig{DGM-ACT-006-cong-dong}{Biểu đồ hoạt động chức năng "Chia sẻ bài viết cộng đồng"}

Biểu đồ tuần tự mô tả quy trình AI hỗ trợ tổng hợp nội dung và người dùng đăng bài viết chia sẻ:

@fig{DGM-SEQ-006-cong-dong}{Biểu đồ tuần tự chức năng "Chia sẻ bài viết cộng đồng"}

Biểu đồ lớp phân tích tương ứng cho chức năng cộng đồng được minh họa tại Hình {fig:DGM-CLS-006-cong-dong}.

@fig{DGM-CLS-006-cong-dong}{Biểu đồ lớp phân tích chức năng "Chia sẻ bài viết cộng đồng"}

#### 3.2.3.7. Chức năng "Quản trị tri thức điểm đến"

Phân hệ quản trị tri thức giúp hệ thống liên tục làm giàu dữ liệu bản địa phục vụ chất lượng gợi ý của AI:
- Quản trị viên duyệt danh sách bài viết cộng đồng, lựa chọn bài viết có giá trị trải nghiệm cao và nhấn nút "Trích xuất tri thức". Giao diện gọi phương thức `extractKnowledge()` của `AdminController`. Bộ điều khiển kiểm tra quyền quản trị qua `kiemTraQuyenQuanTri()`, trích xuất nội dung từ thực thể `BLOG_POSTS` qua `layNoiDungBaiViet()`, thực hiện chuẩn hóa dữ liệu và lọc bỏ các chỉ dẫn bất thường qua `chuanHoaTriThucVaLocDocHai()`, sau đó trả về bản nháp tri thức lên giao diện thẩm định.
- Quản trị viên kiểm tra nội dung, gán danh mục và mức độ ưu tiên, rồi nhấn nút "Xác nhận lưu vào Dataset". Giao diện gọi hàm `createKnowledge()` của `AdminController`. Bộ điều khiển lưu bản ghi tri thức chính thức vào thực thể `DESTINATION_KNOWLEDGE` qua `luuTriThucDiemDen()`, làm phong phú thêm kho dữ liệu ngữ cảnh cho toàn bộ hệ thống.

@fig{DGM-ACT-007-tri-thuc}{Biểu đồ hoạt động chức năng "Quản trị tri thức điểm đến"}

Biểu đồ tuần tự mô tả quy trình trích xuất, thẩm định và lưu trữ tri thức điểm đến của quản trị viên:

@fig{DGM-SEQ-007-tri-thuc}{Biểu đồ tuần tự chức năng "Quản trị tri thức điểm đến"}

Biểu đồ lớp phân tích chức năng quản trị tri thức được thể hiện tại Hình {fig:DGM-CLS-007-tri-thuc}.

@fig{DGM-CLS-007-tri-thuc}{Biểu đồ lớp phân tích chức năng "Quản trị tri thức điểm đến"}

## 3.3. Thiết kế Frontend

### 3.3.1. Nguyên tắc thiết kế giao diện

Giao diện người dùng của hệ thống TripMind được thiết kế theo các nguyên tắc cốt lõi: tổ chức theo dòng thời gian trực quan giúp người dùng dễ nắm bắt trình tự hoạt động; tối ưu hóa thiết kế đáp ứng trên máy tính và thiết bị di động; phản hồi trạng thái tức thì qua khung xương tải trước và thông báo nổi; đồng thời hỗ trợ đầy đủ hai chế độ hiển thị sáng và tối bảo vệ thị giác.

### 3.3.2. Thiết kế các màn hình giao diện chính

Dưới đây là các màn hình giao diện cốt lõi của hệ thống TripMind được xây dựng hoàn chỉnh.

#### 3.3.2.1. Giao diện "Đăng nhập, đăng ký"

Màn hình cho phép người dùng đăng nhập vào hệ thống hoặc tạo tài khoản mới. Giao diện cung cấp cơ chế kiểm tra tính hợp lệ của dữ liệu ngay tại máy khách và hiển thị các thông báo trạng thái rõ ràng.

@fig{UI-001-auth}{Hình dung giao diện "Đăng nhập, đăng ký"}

#### 3.3.2.2. Giao diện "Danh sách chuyến đi và tạo chuyến đi"

Trang chủ người dùng hiển thị tổng quan các chuyến đi đang lên kế hoạch, chuyến đi sắp tới và chuyến đi đã kết thúc. Tại đây tích hợp ô nhập liệu thông minh cho phép nhập câu mô tả tự do để AI tự động phân tích và tạo lập chuyến đi.

@fig{UI-002-dashboard}{Hình dung giao diện "Danh sách chuyến đi và tạo chuyến đi"}

#### 3.3.2.3. Giao diện "Chi tiết chuyến đi"

Màn hình làm việc chính của người dùng với chuyến đi, tích hợp hiển thị dòng thời gian các ngày lịch trình, thông tin thời tiết dự báo, khung bản đồ tương tác và thanh trò chuyện trực tiếp với trợ lý thông minh AI ở khung bên phải.

@fig{UI-003-trip-detail}{Hình dung giao diện "Chi tiết chuyến đi", trợ lý AI và thêm hoạt động}

#### 3.3.2.4. Giao diện "Ngân sách và danh sách chuẩn bị"

Màn hình quản lý tài chính và hành lý cho chuyến đi. Phía trên hiển thị biểu đồ phân bổ ngân sách và tổng chi phí thực tế; phía dưới là danh mục đồ dùng cần mang kèm trạng thái kiểm tra theo từng nhóm đồ.

@fig{UI-004-budget-checklist}{Hình dung giao diện "Ngân sách và danh sách chuẩn bị"}

#### 3.3.2.5. Giao diện "Khám phá địa điểm"

Phân hệ cho phép người dùng tìm kiếm các danh lam thắng cảnh, nhà hàng, khách sạn tại các điểm đến; hiển thị hình ảnh, địa chỉ, đánh giá của cộng đồng và nút bấm một chạm để đưa nhanh địa điểm vào lịch trình chuyến đi hiện tại.

@fig{UI-005-places}{Hình dung giao diện "Khám phá địa điểm"}

#### 3.3.2.6. Giao diện "Cộng đồng"

Trang mạng xã hội du lịch nội bộ nơi các thành viên chia sẻ bài viết cảm nhận, đăng tải hình ảnh và lịch trình thực tế đã trải nghiệm để các thành viên khác học hỏi và bình luận trao đổi.

@fig{UI-006-community}{Hình dung giao diện "Cộng đồng" và viết bài chia sẻ}

#### 3.3.2.7. Giao diện "Quản trị hệ thống"

Bảng điều khiển chuyên biệt dành riêng cho quản trị viên nhằm theo dõi số liệu vận hành hệ thống, kiểm duyệt bài viết cộng đồng và biên tập tri thức điểm đến để phục vụ làm giàu ngữ cảnh cho tác tử AI.

@fig{UI-007-admin}{Hình dung giao diện "Quản trị hệ thống"}
