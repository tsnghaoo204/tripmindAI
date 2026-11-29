# CHƯƠNG 3. THIẾT KẾ HỆ THỐNG TRIPMIND

Chương này chuyển các yêu cầu đã phân tích thành thiết kế kỹ thuật cho hệ thống TripMind, bao gồm kiến trúc tổng thể, thiết kế cơ sở dữ liệu, các biểu đồ thiết kế cho 6 nhóm chức năng cốt lõi và thiết kế giao diện người dùng.

## 3.1. Thiết kế kiến trúc hệ thống

Hệ thống được thiết kế theo mô hình Client – Server phân lớp. Phía máy khách là ứng dụng web đơn trang xây dựng bằng React và TypeScript; phía máy chủ là ứng dụng Spring Boot tổ chức thành các tầng Điều khiển, Nghiệp vụ, Tác tử AI và Truy cập dữ liệu.

Giao tiếp chính sử dụng RESTful API chuẩn JSON qua HTTPS; riêng trò chuyện trợ lý AI và theo dõi tiến độ sinh lịch trình dùng Server-Sent Events để truyền dữ liệu thời gian thực. Mọi truy vấn dữ liệu đều kiểm tra quyền sở hữu ở máy chủ, tách biệt các lời gọi dịch vụ ngoài khỏi giao dịch cơ sở dữ liệu và chỉ cập nhật lịch trình khi người dùng phê duyệt đề xuất.

@fig{DGM-ARC-001-tong-the}{Kiến trúc tổng thể hệ thống TripMind}

Vai trò từng thành phần được tóm tắt trong Bảng {tab:T-ARCH}.

@table[T-ARCH]{Các thành phần kiến trúc của hệ thống TripMind}{4.2,11.8}
| Thành phần | Mô tả chức năng |
|---|---|
| Frontend Client | Giao diện React hiển thị dữ liệu, lưu phiên đăng nhập, gửi yêu cầu API và nhận luồng SSE. |
| Security & Interceptor | Xác thực JWT, kiểm tra phiên bản mã phiên, giới hạn tần suất và phân quyền theo vai trò. |
| REST Controller | Tiếp nhận yêu cầu HTTP, kiểm thực dữ liệu đầu vào và chuyển giao cho tầng dịch vụ. |
| Business Services | Thực thi nghiệp vụ chuyến đi, lịch trình, tối ưu thứ tự, ngân sách, hành lý và thời tiết. |
| AI Agent Orchestrator | Điều phối vòng lặp công cụ, tạo và kiểm chứng đề xuất lịch trình, kết nối tới cổng AI. |
| Data Access Repositories | Giao tiếp cơ sở dữ liệu qua Spring Data JPA và quản lý giao dịch dữ liệu. |
| PostgreSQL Database | Lưu trữ dữ liệu quan hệ, hỗ trợ JSONB và các ràng buộc toàn vẹn. |
| Redis In-Memory Cache | Giới hạn tần suất, khóa đăng nhập sai, lưu đệm thời tiết/địa điểm và hàng đợi nền. |
| External API Services | Cổng kết nối mô hình AI 9router chuẩn OpenAI, Google Places, Google Time Zone và Open-Meteo. |

## 3.2. Thiết kế Backend

### 3.2.1. Thiết kế cơ sở dữ liệu

Cơ sở dữ liệu PostgreSQL gồm đúng **18 bảng** quản lý 5 nhóm thông tin: tài khoản và sở thích người dùng (bảng users); danh mục điểm đến, địa điểm thực và đánh giá hoặc lưu trữ của người dùng (destinations, places, user_places); chuyến đi, ngày hành trình, hoạt động và phương án thay thế (trips, itinerary_days, activities, activity_alternatives); ngân sách, chi tiêu và danh sách chuẩn bị (expenses, trip_checklist_items); cùng trợ lý AI, cộng đồng và kho tri thức (conversations, messages, ai_tool_executions, ai_proposals, destination_knowledge, blog_posts, blog_comments, blog_upvotes).

Toàn bộ các bảng sử dụng **khóa chính kiểu chuỗi định danh có tiền tố** VARCHAR(20) (chẳng hạn USER0000001, DEST0000001, TRIP0000001, ACT0000001), tự động sinh từ bộ đếm tự tăng của PostgreSQL kết hợp hàm đệm 7 chữ số, giúp phân biệt trực quan loại thực thể ngay ở tầng dữ liệu và giao tiếp API. Các bảng có mối quan hệ gắn bó chặt chẽ được gộp hợp lý mà không làm thay đổi logic nghiệp vụ: thông tin sở thích cá nhân 1–1 được gộp vào bảng users; dữ liệu lưu và đánh giá địa điểm theo người dùng được hợp nhất vào user_places; dữ liệu bình chọn bài viết và bình luận được hợp nhất vào blog_upvotes kèm ràng buộc kiểm tra loại trừ lẫn nhau. Thời gian lưu kèm múi giờ (TIMESTAMPTZ), tiền tệ lưu bằng số nguyên BIGINT và dữ liệu mở rộng dùng JSONB.

@fig{DGM-ERD-001-tong-the}{Biểu đồ quan hệ thực thể (ERD) tổng thể hệ thống TripMind}

Toàn bộ 18 bảng dữ liệu trong cơ sở dữ liệu PostgreSQL và khóa chính tương ứng được tổng hợp tại Bảng {tab:T-DB-TABLES}.

@table[T-DB-TABLES]{Tổng hợp toàn bộ 18 bảng dữ liệu của hệ thống TripMind}{1.1,4.0,2.7,8.2}
| STT | Tên bảng | Tiền tố khóa chính | Vai trò trong hệ thống |
|---|---|---|---|
| 1 | users | USER (USER0000001) | Lưu tài khoản, mật khẩu băm BCrypt, vai trò, số phiên bản mã thông báo và sở thích cá nhân. |
| 2 | destinations | DEST (DEST0000001) | Lưu danh mục điểm đến chuẩn hóa kèm tọa độ địa lý và múi giờ chuẩn IANA. |
| 3 | places | PLACE (PLACE0000001) | Lưu địa điểm thực từ Google Places hoặc danh mục nội bộ phục vụ gắn lịch trình. |
| 4 | trips | TRIP (TRIP0000001) | Lưu chuyến đi, khung ngày, ngân sách, tiền tệ, sở thích, hồ sơ đoàn và giai đoạn. |
| 5 | user_places | UPLC (UPLC0000001) | Lưu trạng thái lưu địa điểm yêu thích và đánh giá thích/không thích của người dùng. |
| 6 | itinerary_days | DAY (DAY0000001) | Lưu danh sách các ngày hành trình liên tiếp thuộc từng chuyến đi. |
| 7 | activities | ACT (ACT0000001) | Lưu hoạt động theo ngày kèm khung giờ, chi phí ước tính, phương tiện và trạng thái thực thi. |
| 8 | activity_alternatives | ALT (ALT0000001) | Lưu các địa điểm thay thế theo 3 phân khúc chi phí cho một hoạt động. |
| 9 | expenses | EXP (EXP0000001) | Lưu khoản chi tiêu thực tế phát sinh theo hạng mục, ngày chi và nguồn ghi nhận. |
| 10 | trip_checklist_items | CHK (CHK0000001) | Lưu đầu mục hành lý và việc cần chuẩn bị kèm hạn chót, nguồn gợi ý và lý do. |
| 11 | conversations | CONV (CONV0000001) | Lưu các phiên hội thoại với trợ lý AI gắn với người dùng và chuyến đi. |
| 12 | messages | MSG (MSG0000001) | Lưu tin nhắn hội thoại, yêu cầu gọi công cụ, thống kê token và tệp đính kèm. |
| 13 | ai_tool_executions | TOOL (TOOL0000001) | Lưu nhật ký gọi công cụ nghiệp vụ của AI gồm tham số, kết quả và thời gian chạy. |
| 14 | ai_proposals | PROP (PROP0000001) | Lưu đề xuất chỉnh sửa từ AI, chênh lệch chi phí, hạn hiệu lực và dữ liệu hoàn tác. |
| 15 | destination_knowledge | KNOW (KNOW0000001) | Lưu kho tri thức kinh nghiệm theo điểm đến phục vụ đưa vào ngữ cảnh trợ lý AI. |
| 16 | blog_posts | POST (POST0000001) | Lưu bài viết chia sẻ cộng đồng gắn chuyến đi và liên kết mục tri thức được chuyển đổi. |
| 17 | blog_comments | CMT (CMT0000001) | Lưu bình luận của người dùng dưới mỗi bài viết cộng đồng. |
| 18 | blog_upvotes | UPV (UPV0000001) | Lưu lượt bình chọn hợp nhất cho bài viết hoặc bình luận cộng đồng. |

#### 3.2.1.1. Đặc tả chi tiết cấu trúc 18 bảng dữ liệu

Chi tiết cấu trúc từng cột, kiểu dữ liệu, khóa và ràng buộc của cả 18 bảng trong cơ sở dữ liệu PostgreSQL được đặc tả lần lượt từ Bảng {tab:T-TBL-01} đến Bảng {tab:T-TBL-18}.

@table[T-TBL-01]{Đặc tả bảng users (Tiền tố USER, Bộ đếm seq_users)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_users | Định danh duy nhất người dùng dạng USER0000001. |
| 2 | email | VARCHAR(255) | NOT NULL, UNIQUE | Địa chỉ thư điện tử dùng đăng nhập. |
| 3 | password_hash | VARCHAR(72) | NOT NULL | Mật khẩu đã băm bằng thuật toán BCrypt. |
| 4 | name | VARCHAR(120) | NOT NULL | Họ và tên hiển thị của người dùng. |
| 5 | avatar_url | TEXT | NULL | Đường dẫn ảnh đại diện lưu trữ đối tượng MinIO (dạng users/USER0000001/avatar.jpg) hoặc URL ngoài. |
| 6 | role | VARCHAR(16) | NOT NULL, CHECK (USER, ADMIN) | Vai trò phân quyền mặc định USER. |
| 7 | is_active | BOOLEAN | NOT NULL, mặc định true | Trạng thái hoạt động hay bị khóa tài khoản. |
| 8 | token_version | INTEGER | NOT NULL, mặc định 0 | Số phiên bản mã JWT để thu hồi phiên cũ. |
| 9 | travel_style | VARCHAR(16) | CHECK (RELAXED, BALANCED, FAST_PACED) | Nhịp độ du lịch ưa thích mặc định. |
| 10 | budget_preference | VARCHAR(16) | CHECK (BUDGET, MODERATE, LUXURY) | Mức chi tiêu mặc định của người dùng. |
| 11 | preferences_json | JSONB | NOT NULL, mặc định mảng rỗng | Danh sách nhãn sở thích cá nhân mở rộng. |
| 12 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm khởi tạo tài khoản. |
| 13 | updated_at | TIMESTAMPTZ | NOT NULL | Thời điểm cập nhật hồ sơ gần nhất. |

@table[T-TBL-02]{Đặc tả bảng destinations (Tiền tố DEST, Bộ đếm seq_destinations)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_destinations | Định danh điểm đến dạng DEST0000001. |
| 2 | provider | VARCHAR(24) | NOT NULL, CHECK (MANUAL, GOOGLE, MAPBOX) | Nguồn cung cấp dữ liệu điểm đến mặc định MANUAL. |
| 3 | external_id | VARCHAR(255) | NULL | Mã điểm đến trên hệ thống bản đồ ngoài. |
| 4 | name | VARCHAR(160) | NOT NULL | Tên địa phương hoặc thành phố du lịch. |
| 5 | country | VARCHAR(80) | NOT NULL | Quốc gia trực thuộc điểm đến. |
| 6 | latitude | NUMERIC(9,6) | NOT NULL | Vĩ độ tâm điểm đến. |
| 7 | longitude | NUMERIC(9,6) | NOT NULL | Kinh độ tâm điểm đến. |
| 8 | timezone | VARCHAR(64) | NOT NULL | Múi giờ chuẩn IANA phục vụ tính giai đoạn. |
| 9 | metadata | JSONB | NULL | Thông tin bổ sung của điểm đến. |
| 10 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm tạo bản ghi điểm đến. |

@table[T-TBL-03]{Đặc tả bảng places (Tiền tố PLACE, Bộ đếm seq_places)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_places | Định danh địa điểm dạng PLACE0000001. |
| 2 | provider | VARCHAR(24) | NOT NULL | Nguồn dữ liệu địa điểm (GOOGLE hoặc INTERNAL). |
| 3 | external_id | VARCHAR(255) | NOT NULL, UQ với provider | Mã địa điểm ngoài, chống lưu trùng theo cặp nguồn. |
| 4 | name | VARCHAR(255) | NOT NULL | Tên chính thức của địa điểm. |
| 5 | category | VARCHAR(64) | NULL | Nhóm loại hình địa điểm (ăn uống, tham quan, lưu trú). |
| 6 | latitude | NUMERIC(9,6) | NOT NULL | Vĩ độ vị trí trên bản đồ. |
| 7 | longitude | NUMERIC(9,6) | NOT NULL | Kinh độ vị trí trên bản đồ. |
| 8 | rating | NUMERIC(2,1) | CHECK từ 0 đến 5 | Điểm đánh giá trung bình của địa điểm. |
| 9 | user_ratings_total | INTEGER | mặc định 0 | Tổng số lượt đánh giá từ nguồn ngoài. |
| 10 | price_level | SMALLINT | CHECK từ 0 đến 4 | Thang mức giá tham khảo 0 đến 4. |
| 11 | address | TEXT | NULL | Địa chỉ chi tiết của địa điểm. |
| 12 | phone_number | VARCHAR(32) | NULL | Số điện thoại liên hệ của cơ sở. |
| 13 | website_url | TEXT | NULL | Trang web chính thức nếu có. |
| 14 | opening_hours | JSONB | NULL | Lịch giờ mở cửa theo các ngày trong tuần. |
| 15 | reviews | JSONB | NULL | Một số nhận xét mẫu từ người dùng thực. |
| 16 | photo_urls | JSONB | NULL | Danh sách đường dẫn đối tượng MinIO (dạng places/PLACE0000001/photo-1.jpg) hoặc URL ngoài. |
| 17 | metadata | JSONB | NULL | Siêu dữ liệu bổ sung từ API địa điểm. |
| 18 | adopted_via | VARCHAR(16) | NOT NULL, CHECK 4 nguồn | Cơ chế nạp vào CSDL (SAVED, ITINERARY, PROPOSAL, AI_GENERATE). |
| 19 | adopted_at | TIMESTAMPTZ | NOT NULL | Thời điểm địa điểm được sử dụng trong hệ thống. |
| 20 | fetched_at | TIMESTAMPTZ | NOT NULL | Thời điểm đồng bộ thông tin gần nhất. |
| 21 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm tạo bản ghi đầu tiên. |

@table[T-TBL-04]{Đặc tả bảng trips (Tiền tố TRIP, Bộ đếm seq_trips)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_trips | Định danh chuyến đi dạng TRIP0000001. |
| 2 | user_id | VARCHAR(20) | NOT NULL, FK → users(id) | Chủ sở hữu chuyến đi. |
| 3 | destination_id | VARCHAR(20) | NOT NULL, FK → destinations(id) | Điểm đến chính của chuyến đi. |
| 4 | name | VARCHAR(160) | NOT NULL | Tên hiển thị chuyến đi do người dùng đặt. |
| 5 | start_date | DATE | NOT NULL | Ngày khởi hành chuyến đi. |
| 6 | end_date | DATE | NOT NULL, CHECK end ≥ start | Ngày kết thúc, tối đa 30 ngày so với ngày đầu. |
| 7 | travelers | SMALLINT | NOT NULL, CHECK ≥ 1 | Số lượng thành viên tham gia. |
| 8 | budget | BIGINT | CHECK ≥ 0 | Ngân sách mục tiêu dự kiến (VND hoặc ngoại tệ). |
| 9 | currency | CHAR(3) | NOT NULL, mặc định VND | Mã đơn vị tiền tệ chuẩn ISO 4217. |
| 10 | travel_style | VARCHAR(16) | CHECK 3 mức | Phong cách lịch trình riêng của chuyến đi. |
| 11 | budget_preference | VARCHAR(16) | CHECK 3 mức | Phân khúc chi tiêu của chuyến đi. |
| 12 | preferences_json | JSONB | NOT NULL, mặc định mảng rỗng | Danh sách sở thích ưu tiên cho chuyến đi. |
| 13 | group_profile | JSONB | NOT NULL, mặc định rỗng | Cơ cấu đoàn đi (trẻ em, người lớn tuổi, lưu ý ăn uống). |
| 14 | travel_plan | JSONB | NOT NULL, mặc định rỗng | Thông tin tổng quan kế hoạch và di chuyển. |
| 15 | phase_override | VARCHAR(8) | CHECK (BEFORE, DURING, AFTER) | Giai đoạn ép thủ công khi kiểm thử hoặc theo dõi. |
| 16 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm tạo chuyến đi. |
| 17 | updated_at | TIMESTAMPTZ | NOT NULL | Thời điểm cập nhật chuyến đi gần nhất. |

@table[T-TBL-05]{Đặc tả bảng user_places (Tiền tố UPLC, Bộ đếm seq_user_places)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_user_places | Định danh quan hệ người dùng – địa điểm dạng UPLC0000001. |
| 2 | user_id | VARCHAR(20) | NOT NULL, FK → users(id) | Người dùng thực hiện lưu hoặc đánh giá. |
| 3 | place_id | VARCHAR(20) | NOT NULL, FK → places(id) | Địa điểm được tương tác (UQ theo cặp với user_id). |
| 4 | trip_id | VARCHAR(20) | FK → trips(id) | Chuyến đi liên quan khi đánh giá địa điểm sau đi. |
| 5 | is_saved | BOOLEAN | NOT NULL, mặc định false | Đánh dấu địa điểm đã được lưu yêu thích. |
| 6 | verdict | VARCHAR(8) | CHECK (LIKE, DISLIKE) | Đánh giá hài lòng hoặc loại trừ khỏi gợi ý AI. |
| 7 | note | VARCHAR(200) | NULL | Ghi chú ngắn cá nhân hóa về địa điểm. |
| 8 | saved_at | TIMESTAMPTZ | NULL | Thời điểm lưu địa điểm yêu thích. |
| 9 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm tạo bản ghi. |
| 10 | updated_at | TIMESTAMPTZ | NOT NULL | Thời điểm cập nhật bản ghi gần nhất. |

@table[T-TBL-06]{Đặc tả bảng itinerary_days (Tiền tố DAY, Bộ đếm seq_itinerary_days)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_itinerary_days | Định danh ngày hành trình dạng DAY0000001. |
| 2 | trip_id | VARCHAR(20) | NOT NULL, FK → trips(id) | Chuyến đi chứa ngày hành trình (UQ với day_number). |
| 3 | day_number | SMALLINT | NOT NULL, CHECK ≥ 1 | Số thứ tự ngày trong chuyến đi. |
| 4 | date | DATE | NOT NULL | Ngày dương lịch tương ứng. |
| 5 | note | TEXT | NULL | Ghi chú tổng quan cho cả ngày. |
| 6 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm khởi tạo ngày hành trình. |

@table[T-TBL-07]{Đặc tả bảng activities (Tiền tố ACT, Bộ đếm seq_activities)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_activities | Định danh hoạt động dạng ACT0000001. |
| 2 | itinerary_day_id | VARCHAR(20) | NOT NULL, FK → itinerary_days(id) | Ngày hành trình chứa hoạt động. |
| 3 | title | VARCHAR(200) | NOT NULL | Tên hoạt động hiển thị trên dòng thời gian. |
| 4 | place_id | VARCHAR(20) | FK → places(id) | Liên kết địa điểm thực tế nếu có. |
| 5 | activity_type | VARCHAR(16) | NOT NULL, CHECK 6 loại | Loại (SIGHTSEEING, FOOD, TRANSPORT, ACCOMMODATION, REST, OTHER). |
| 6 | created_by | VARCHAR(8) | NOT NULL, CHECK (USER, AI) | Nguồn tạo bởi người dùng hoặc AI. |
| 7 | start_time | TIME | NULL | Giờ bắt đầu dự kiến trong ngày. |
| 8 | end_time | TIME | NULL | Giờ kết thúc dự kiến (hợp lệ sau start_time). |
| 9 | estimated_cost | BIGINT | CHECK ≥ 0 | Chi phí ước tính của hoạt động. |
| 10 | estimated_cost_source | VARCHAR(12) | CHECK (USER, PRICE_LEVEL, AI) | Nguồn xác định chi phí ước tính. |
| 11 | transportation_mode | VARCHAR(16) | NULL | Phương tiện di chuyển gợi ý hoặc chọn tay. |
| 12 | notes | TEXT | NULL | Ghi chú chi tiết, nhắc nhở cho hoạt động. |
| 13 | order_index | SMALLINT | NOT NULL, CHECK ≥ 0 | Vị trí sắp xếp thứ tự trong ngày. |
| 14 | status | VARCHAR(10) | NOT NULL, CHECK 4 trạng thái | Trạng thái thực hiện (PLANNED, DOING, DONE, SKIPPED). |
| 15 | actual_start | TIME | NULL | Giờ bắt đầu thực tế trong chuyến đi. |
| 16 | actual_end | TIME | NULL | Giờ kết thúc thực tế trong chuyến đi. |
| 17 | skip_reason | VARCHAR(12) | NULL | Lý do bỏ qua hoạt động nếu có. |
| 18 | from_proposal_id | VARCHAR(20) | FK → ai_proposals(id) | Đề xuất AI đã sinh hoặc sửa hoạt động này. |
| 19 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm tạo hoạt động. |
| 20 | updated_at | TIMESTAMPTZ | NOT NULL | Thời điểm cập nhật hoạt động gần nhất. |

@table[T-TBL-08]{Đặc tả bảng activity_alternatives (Tiền tố ALT, Bộ đếm seq_activity_alternatives)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_activity_alternatives | Định danh phương án thay thế dạng ALT0000001. |
| 2 | activity_id | VARCHAR(20) | NOT NULL, FK → activities(id) | Hoạt động gốc cần gợi ý phương án thay thế. |
| 3 | place_id | VARCHAR(20) | FK → places(id) | Mã địa điểm thực gắn với phương án thay thế. |
| 4 | place_name | VARCHAR(200) | NULL | Tên địa điểm thay thế hiển thị nhanh. |
| 5 | title | VARCHAR(200) | NOT NULL | Tiêu đề phương án đề xuất. |
| 6 | tier | VARCHAR(20) | NOT NULL, CHECK 3 mức | Phân khúc BUDGET, BALANCED hoặc PREMIUM. |
| 7 | tier_label | VARCHAR(60) | NULL | Nhãn tiếng Việt mô tả phân khúc chi phí. |
| 8 | estimated_cost | BIGINT | CHECK ≥ 0 | Chi phí ước tính của phương án thay thế. |
| 9 | rating | NUMERIC(2,1) | NULL | Điểm đánh giá của địa điểm thay thế. |
| 10 | user_ratings_total | INTEGER | NULL | Số lượt đánh giá địa điểm thay thế. |
| 11 | address | TEXT | NULL | Địa chỉ địa điểm thay thế. |
| 12 | photo_url | TEXT | NULL | Đường dẫn đối tượng MinIO (dạng alternatives/ALT0000001/photo.jpg) hoặc URL ngoài. |
| 13 | is_selected | BOOLEAN | NOT NULL, mặc định false | Đánh dấu phương án đã được người dùng chọn áp dụng. |
| 14 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm sinh phương án thay thế. |

@table[T-TBL-09]{Đặc tả bảng expenses (Tiền tố EXP, Bộ đếm seq_expenses)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_expenses | Định danh khoản chi tiêu dạng EXP0000001. |
| 2 | trip_id | VARCHAR(20) | NOT NULL, FK → trips(id) | Chuyến đi phát sinh khoản chi. |
| 3 | activity_id | VARCHAR(20) | FK → activities(id) | Hoạt động liên quan trực tiếp (nếu có). |
| 4 | category | VARCHAR(16) | NOT NULL, CHECK 6 nhóm | Nhóm chi phí (lưu trú, ăn uống, di chuyển, tham quan, mua sắm, khác). |
| 5 | amount | BIGINT | NOT NULL, CHECK ≥ 0 | Số tiền chi tiêu thực tế. |
| 6 | currency | CHAR(3) | NOT NULL | Đơn vị tiền tệ khớp với chuyến đi. |
| 7 | description | VARCHAR(255) | NULL | Mô tả nội dung khoản chi. |
| 8 | expense_date | DATE | NOT NULL | Ngày phát sinh khoản chi tiêu. |
| 9 | source | VARCHAR(8) | NOT NULL, CHECK (FORM, CHAT) | Nguồn ghi nhận từ biểu mẫu hay hội thoại AI. |
| 10 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm lưu khoản chi. |

@table[T-TBL-10]{Đặc tả bảng trip_checklist_items (Tiền tố CHK, Bộ đếm seq_trip_checklist_items)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_trip_checklist_items | Định danh mục chuẩn bị dạng CHK0000001. |
| 2 | trip_id | VARCHAR(20) | NOT NULL, FK → trips(id) | Chuyến đi chứa mục chuẩn bị. |
| 3 | kind | VARCHAR(8) | NOT NULL, CHECK 2 loại | Phân loại đồ dùng mang theo (PACK) hoặc việc cần làm. |
| 4 | title | VARCHAR(120) | NOT NULL | Tên vật dụng hoặc đầu việc. |
| 5 | category | VARCHAR(16) | NULL | Nhóm đồ dùng (giấy tờ, trang phục, y tế, điện tử). |
| 6 | due_date | DATE | NULL | Hạn hoàn thành việc cần chuẩn bị. |
| 7 | is_done | BOOLEAN | NOT NULL, mặc định false | Trạng thái đã chuẩn bị xong hay chưa. |
| 8 | source | VARCHAR(10) | NOT NULL, CHECK (USER, SUGGESTED, AI) | Nguồn tạo do người dùng, quy tắc gợi ý hoặc AI. |
| 9 | reason | VARCHAR(200) | NULL | Giải thích lý do gợi ý theo thời tiết hoặc đoàn đi. |
| 10 | order_index | SMALLINT | NOT NULL, mặc định 0 | Thứ tự hiển thị trong danh sách. |
| 11 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm thêm mục chuẩn bị. |
| 12 | updated_at | TIMESTAMPTZ | NOT NULL | Thời điểm cập nhật trạng thái gần nhất. |

@table[T-TBL-11]{Đặc tả bảng conversations (Tiền tố CONV, Bộ đếm seq_conversations)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_conversations | Định danh phiên hội thoại dạng CONV0000001. |
| 2 | user_id | VARCHAR(20) | NOT NULL, FK → users(id) | Người dùng thực hiện cuộc trò chuyện. |
| 3 | trip_id | VARCHAR(20) | FK → trips(id) | Chuyến đi gắn với ngữ cảnh hội thoại. |
| 4 | title | VARCHAR(200) | NULL | Tiêu đề tóm tắt cuộc hội thoại. |
| 5 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm mở hội thoại. |
| 6 | updated_at | TIMESTAMPTZ | NOT NULL | Thời điểm có tin nhắn mới gần nhất. |

@table[T-TBL-12]{Đặc tả bảng messages (Tiền tố MSG, Bộ đếm seq_messages)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_messages | Định danh tin nhắn dạng MSG0000001. |
| 2 | conversation_id | VARCHAR(20) | NOT NULL, FK → conversations(id) | Phiên hội thoại chứa tin nhắn. |
| 3 | role | VARCHAR(12) | NOT NULL, CHECK 4 vai trò | Vai trò gửi (SYSTEM, USER, ASSISTANT, TOOL). |
| 4 | content | TEXT | NULL | Nội dung văn bản tin nhắn. |
| 5 | tool_calls_json | JSONB | NULL | Danh sách hàm công cụ mô hình yêu cầu thực thi. |
| 6 | tool_call_id | VARCHAR(64) | NULL | Mã định danh lượt gọi công cụ tương ứng. |
| 7 | token_usage | JSONB | NULL | Thống kê lượng token đầu vào và đầu ra. |
| 8 | attachments_json | JSONB | NULL | Dữ liệu đính kèm hoặc thẻ đề xuất kèm tin nhắn. |
| 9 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm ghi nhận tin nhắn. |

@table[T-TBL-13]{Đặc tả bảng ai_tool_executions (Tiền tố TOOL, Bộ đếm seq_ai_tool_executions)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_ai_tool_executions | Định danh nhật ký công cụ dạng TOOL0000001. |
| 2 | conversation_id | VARCHAR(20) | FK → conversations(id) | Phiên hội thoại phát sinh lời gọi công cụ. |
| 3 | message_id | VARCHAR(20) | FK → messages(id) | Tin nhắn liên kết tới lượt thực thi công cụ. |
| 4 | trip_id | VARCHAR(20) | FK → trips(id) | Chuyến đi được truy vấn khi thực thi. |
| 5 | user_id | VARCHAR(20) | FK → users(id) | Người dùng kích hoạt yêu cầu AI. |
| 6 | tool_name | VARCHAR(64) | NOT NULL | Tên công cụ nghiệp vụ được gọi. |
| 7 | arguments | JSONB | NULL | Tham số đầu vào mô hình truyền cho công cụ. |
| 8 | result | JSONB | NULL | Kết quả công cụ trả về (đã giới hạn kích thước). |
| 9 | status | VARCHAR(12) | NOT NULL, CHECK (OK, ERROR, TIMEOUT) | Trạng thái kết thúc lời gọi công cụ. |
| 10 | error_message | TEXT | NULL | Thông tin lỗi phục vụ giám sát nếu thất bại. |
| 11 | execution_time_ms | INTEGER | NOT NULL | Thời gian thực thi tính bằng mili-giây. |
| 12 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm ghi nhật ký thực thi. |

@table[T-TBL-14]{Đặc tả bảng ai_proposals (Tiền tố PROP, Bộ đếm seq_ai_proposals)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_ai_proposals | Định danh đề xuất AI dạng PROP0000001. |
| 2 | trip_id | VARCHAR(20) | NOT NULL, FK → trips(id) | Chuyến đi mục tiêu áp dụng đề xuất. |
| 3 | conversation_id | VARCHAR(20) | FK → conversations(id) | Phiên hội thoại sinh đề xuất (nếu qua chat). |
| 4 | message_id | VARCHAR(20) | FK → messages(id) | Tin nhắn chứa thẻ đề xuất. |
| 5 | summary | TEXT | NOT NULL | Tóm tắt nội dung các thay đổi do AI đề xuất. |
| 6 | changes_json | JSONB | NOT NULL | Danh sách thao tác thêm, sửa, xóa, sắp xếp lại. |
| 7 | estimated_cost_delta | BIGINT | NULL | Chênh lệch chi phí dự kiến khi áp dụng. |
| 8 | travel_time_delta | INTEGER | NULL | Chênh lệch thời gian di chuyển dự kiến. |
| 9 | status | VARCHAR(16) | NOT NULL, CHECK 5 trạng thái | Trạng thái PENDING, APPLIED, REJECTED, EXPIRED, REVERTED. |
| 10 | kind | VARCHAR(12) | NOT NULL, CHECK (ITINERARY, EXPENSE) | Phân loại đề xuất lịch trình hay khoản chi. |
| 11 | evidence_json | JSONB | NULL | Nguồn dữ liệu thực chứng của hoạt động gợi ý. |
| 12 | applied_seq | BIGINT | NULL | Số thứ tự áp dụng nhằm chống hoàn tác sai thứ tự. |
| 13 | undo_json | JSONB | NULL | Ảnh chụp trạng thái trước đó kèm dấu vân tay kiểm tra. |
| 14 | reverted_at | TIMESTAMPTZ | NULL | Thời điểm người dùng hoàn tác đề xuất. |
| 15 | expires_at | TIMESTAMPTZ | NOT NULL | Hạn hiệu lực duyệt (mặc định 30 phút). |
| 16 | applied_at | TIMESTAMPTZ | NULL | Thời điểm người dùng nhấn áp dụng. |
| 17 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm đề xuất được khởi tạo. |

@table[T-TBL-15]{Đặc tả bảng destination_knowledge (Tiền tố KNOW, Bộ đếm seq_destination_knowledge)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_destination_knowledge | Định danh mục tri thức dạng KNOW0000001. |
| 2 | destination_id | VARCHAR(20) | FK → destinations(id) | Điểm đến liên kết (có thể rỗng nếu theo tên). |
| 3 | destination_name | VARCHAR(160) | NOT NULL | Tên điểm đến phục vụ tra cứu ngữ cảnh. |
| 4 | category | VARCHAR(32) | NOT NULL, CHECK 6 nhóm | Nhóm (FOOD, ACCOMMODATION, TRANSPORT, SIGHTSEEING, TIP, WARNING). |
| 5 | title | VARCHAR(255) | NOT NULL | Tiêu đề mục kinh nghiệm hoặc lưu ý. |
| 6 | content | TEXT | NOT NULL | Nội dung chi tiết tri thức điểm đến. |
| 7 | place_name | VARCHAR(200) | NULL | Tên địa điểm cụ thể được nhắc đến. |
| 8 | source_name | VARCHAR(100) | NULL | Tên nguồn tham khảo hoặc tác giả cộng đồng. |
| 9 | source_url | TEXT | NULL | Đường dẫn tham chiếu gốc nếu có. |
| 10 | tags | JSONB | NOT NULL, mặc định mảng rỗng | Thẻ từ khóa phân loại tri thức. |
| 11 | priority | INTEGER | NOT NULL, CHECK 1 đến 3 | Mức độ ưu tiên đưa vào lời nhắc AI. |
| 12 | is_active | BOOLEAN | NOT NULL, mặc định true | Trạng thái bật/tắt sử dụng cho AI. |
| 13 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm tạo mục tri thức. |
| 14 | updated_at | TIMESTAMPTZ | NOT NULL | Thời điểm cập nhật tri thức gần nhất. |

@table[T-TBL-16]{Đặc tả bảng blog_posts (Tiền tố POST, Bộ đếm seq_blog_posts)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_blog_posts | Định danh bài viết dạng POST0000001. |
| 2 | user_id | VARCHAR(20) | NOT NULL, FK → users(id) | Tác giả đăng bài viết cộng đồng. |
| 3 | trip_id | VARCHAR(20) | FK → trips(id) | Chuyến đi gắn kèm cho phép người khác sao chép. |
| 4 | destination_name | VARCHAR(160) | NOT NULL | Tên điểm đến chính phục vụ lọc bảng tin. |
| 5 | title | VARCHAR(255) | NOT NULL | Tiêu đề bài viết chia sẻ. |
| 6 | content | TEXT | NOT NULL | Nội dung chi tiết bài viết hoặc bài tổng kết AI. |
| 7 | photo_urls | JSONB | NOT NULL, mặc định mảng rỗng | Danh sách đường dẫn đối tượng MinIO (dạng posts/POST0000001/cover.jpg) hoặc URL đính kèm. |
| 8 | upvote_count | INTEGER | NOT NULL, mặc định 0 | Tổng số lượt bình chọn tích cực của bài viết. |
| 9 | comment_count | INTEGER | NOT NULL, mặc định 0 | Tổng số bình luận thuộc bài viết. |
| 10 | converted_to_knowledge_id | VARCHAR(20) | FK → destination_knowledge(id) | Mục tri thức đã được quản trị viên chuyển đổi từ bài viết. |
| 11 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm xuất bản bài viết. |
| 12 | updated_at | TIMESTAMPTZ | NOT NULL | Thời điểm chỉnh sửa bài viết gần nhất. |

@table[T-TBL-17]{Đặc tả bảng blog_comments (Tiền tố CMT, Bộ đếm seq_blog_comments)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_blog_comments | Định danh bình luận dạng CMT0000001. |
| 2 | post_id | VARCHAR(20) | NOT NULL, FK → blog_posts(id) | Bài viết chứa bình luận. |
| 3 | user_id | VARCHAR(20) | NOT NULL, FK → users(id) | Người dùng viết bình luận. |
| 4 | content | TEXT | NOT NULL | Nội dung bình luận phản hồi. |
| 5 | upvote_count | INTEGER | NOT NULL, mặc định 0 | Tổng số lượt bình chọn cho bình luận. |
| 6 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm gửi bình luận. |
| 7 | updated_at | TIMESTAMPTZ | NOT NULL | Thời điểm cập nhật bình luận. |

@table[T-TBL-18]{Đặc tả bảng blog_upvotes (Tiền tố UPV, Bộ đếm seq_blog_upvotes)}{1.1,3.5,2.8,4.0,4.6}
| STT | Tên cột | Kiểu dữ liệu | Ràng buộc / Khóa | Mô tả |
|---|---|---|---|---|
| 1 | id | VARCHAR(20) | PK, mặc định seq_blog_upvotes | Định danh lượt bình chọn dạng UPV0000001. |
| 2 | user_id | VARCHAR(20) | NOT NULL, FK → users(id) | Người dùng thực hiện bình chọn. |
| 3 | post_id | VARCHAR(20) | FK → blog_posts(id) | Bài viết được bình chọn (khi comment_id là NULL). |
| 4 | comment_id | VARCHAR(20) | FK → blog_comments(id) | Bình luận được bình chọn (khi post_id là NULL). |
| 5 | created_at | TIMESTAMPTZ | NOT NULL | Thời điểm bình chọn (UQ theo người dùng với từng đối tượng). |

### 3.2.2. Thiết kế các chức năng hệ thống

Phần này trình bày thiết kế chi tiết 6 nhóm chức năng cốt lõi tương ứng với các ca sử dụng ở chương trước bằng bộ ba biểu đồ hoạt động, biểu đồ tuần tự (có lớp trung gian cơ sở dữ liệu) và biểu đồ lớp phân tích.

#### 3.2.2.1. Chức năng "Xác thực và quản lý tài khoản"

Bao gồm các luồng đăng ký tài khoản với mật khẩu băm BCrypt, đăng nhập bằng JWT có giới hạn số lần nhập sai, cập nhật hồ sơ cá nhân và đổi mật khẩu thu hồi phiên cũ.

- **Biểu đồ hoạt động:**

@fig{DGM-ACT-001-xac-thuc}{Biểu đồ hoạt động chức năng "Xác thực và quản lý tài khoản"}

- **Biểu đồ tuần tự:**

@fig{DGM-SEQ-001-xac-thuc}{Biểu đồ tuần tự chức năng "Xác thực và quản lý tài khoản"}

- **Biểu đồ lớp:**

@fig{DGM-CLS-001-xac-thuc}{Biểu đồ lớp phân tích chức năng "Xác thực và quản lý tài khoản"}

#### 3.2.2.2. Chức năng "Quản lý chuyến đi và lịch trình"

Gồm luồng phân tích mô tả tự nhiên qua 9router để tạo chuyến đi, tìm kiếm địa điểm thực, thêm hoạt động vào ngày, xem phương án thay thế, nhân bản chuyến đi và xuất tệp lịch.

- **Biểu đồ hoạt động:**

@fig{DGM-ACT-002-chuyen-di-lich-trinh}{Biểu đồ hoạt động chức năng "Quản lý chuyến đi và lịch trình"}

- **Biểu đồ tuần tự:**

@fig{DGM-SEQ-002-chuyen-di-lich-trinh}{Biểu đồ tuần tự chức năng "Quản lý chuyến đi và lịch trình"}

- **Biểu đồ lớp:**

@fig{DGM-CLS-002-chuyen-di-lich-trinh}{Biểu đồ lớp phân tích chức năng "Quản lý chuyến đi và lịch trình"}

#### 3.2.2.3. Chức năng "Trợ lý AI lập và điều chỉnh lịch trình"

Gồm luồng sinh lịch trình tự động chạy nền qua Redis kết hợp kiểm chứng địa điểm thực, trò chuyện công cụ qua 9router theo luồng SSE, áp dụng và hoàn tác đề xuất an toàn.

- **Biểu đồ hoạt động:**

@fig{DGM-ACT-003-tro-ly-ai}{Biểu đồ hoạt động chức năng "Trợ lý AI lập và điều chỉnh lịch trình"}

- **Biểu đồ tuần tự:**

@fig{DGM-SEQ-003-tro-ly-ai}{Biểu đồ tuần tự chức năng "Trợ lý AI lập và điều chỉnh lịch trình"}

- **Biểu đồ lớp:**

@fig{DGM-CLS-003-tro-ly-ai}{Biểu đồ lớp phân tích chức năng "Trợ lý AI lập và điều chỉnh lịch trình"}

#### 3.2.2.4. Chức năng "Quản lý ngân sách và chuẩn bị hành lý"

Bao gồm theo dõi tổng hợp dự toán, cảnh báo vượt 90% ngân sách, ghi nhận khoản chi thực tế, gợi ý danh mục đồ dùng theo thời tiết và cập nhật trạng thái chuẩn bị.

- **Biểu đồ hoạt động:**

@fig{DGM-ACT-004-ngan-sach-hanh-ly}{Biểu đồ hoạt động chức năng "Quản lý ngân sách và chuẩn bị hành lý"}

- **Biểu đồ tuần tự:**

@fig{DGM-SEQ-004-ngan-sach-hanh-ly}{Biểu đồ tuần tự chức năng "Quản lý ngân sách và chuẩn bị hành lý"}

- **Biểu đồ lớp:**

@fig{DGM-CLS-004-ngan-sach-hanh-ly}{Biểu đồ lớp phân tích chức năng "Quản lý ngân sách và chuẩn bị hành lý"}

#### 3.2.2.5. Chức năng "Khám phá địa điểm và chia sẻ kinh nghiệm"

Bao gồm tìm kiếm, lưu và đánh giá địa điểm du lịch, dùng AI soạn bản nháp tổng kết chuyến đi, đăng bài viết cộng đồng, bình luận, bình chọn và sao chép lịch trình.

- **Biểu đồ hoạt động:**

@fig{DGM-ACT-005-dia-diem-cong-dong}{Biểu đồ hoạt động chức năng "Khám phá địa điểm và chia sẻ kinh nghiệm"}

- **Biểu đồ tuần tự:**

@fig{DGM-SEQ-005-dia-diem-cong-dong}{Biểu đồ tuần tự chức năng "Khám phá địa điểm và chia sẻ kinh nghiệm"}

- **Biểu đồ lớp:**

@fig{DGM-CLS-005-dia-diem-cong-dong}{Biểu đồ lớp phân tích chức năng "Khám phá địa điểm và chia sẻ kinh nghiệm"}

#### 3.2.2.6. Chức năng "Quản trị hệ thống"

Hỗ trợ quản trị viên quản lý tài khoản người dùng, trích xuất và lưu tri thức điểm đến từ bài viết cộng đồng, đồng thời giám sát số liệu vận hành dịch vụ AI.

- **Biểu đồ hoạt động:**

@fig{DGM-ACT-006-quan-tri}{Biểu đồ hoạt động chức năng "Quản trị hệ thống"}

- **Biểu đồ tuần tự:**

@fig{DGM-SEQ-006-quan-tri}{Biểu đồ tuần tự chức năng "Quản trị hệ thống"}

- **Biểu đồ lớp:**

@fig{DGM-CLS-006-quan-tri}{Biểu đồ lớp phân tích chức năng "Quản trị hệ thống"}

### 3.2.3. Thiết kế các nhóm giao diện lập trình ứng dụng REST

Phía Backend tổ chức 19 bộ điều khiển REST với tổng cộng **92 điểm cuối** chuẩn JSON và Server-Sent Events, sử dụng khóa định danh chuỗi có tiền tố (ví dụ mã chuyến đi hay mã người dùng kiểu chuỗi 20 ký tự) thay cho số nguyên tuần tự nhằm đồng nhất với tầng cơ sở dữ liệu và tăng tính rõ ràng khi gỡ lỗi. Các nhóm dịch vụ API chính được tổng hợp tại Bảng {tab:T-API-GROUPS}.

@table[T-API-GROUPS]{Tổng hợp các nhóm REST API của hệ thống TripMind}{1.2,4.2,2.2,8.4}
| STT | Nhóm API | Số API | Chức năng xử lý chính |
|---|---|---|---|
| 1 | Xác thực và kiểm tra hệ thống | 4 | Đăng ký, đăng nhập cấp mã JWT, lấy thông tin tài khoản hiện tại và kiểm tra trạng thái sống. |
| 2 | Hồ sơ và sở thích người dùng | 5 | Xem, cập nhật hồ sơ cá nhân, đổi mật khẩu tăng số phiên bản mã và cấu hình sở thích du lịch mặc định. |
| 3 | Điểm đến và địa điểm thực | 6 | Tra cứu điểm đến phổ biến, chi tiết điểm đến, tìm kiếm địa điểm thực và gợi ý lân cận từ Google Places. |
| 4 | Lưu và đánh giá địa điểm cá nhân | 8 | Lưu hoặc bỏ lưu địa điểm yêu thích và ghi nhận đánh giá thích hoặc không thích theo chuyến đi. |
| 5 | Quản lý chuyến đi | 8 | Bóc tách câu mô tả tự nhiên bằng AI, tạo, sửa, đổi giai đoạn, nhân bản và xóa chuyến đi. |
| 6 | Lịch trình, ước tính và xuất lịch | 9 | Lấy chi tiết ngày hành trình, thêm, sửa, xóa, sắp xếp hoạt động, chọn phương án thay thế và xuất tệp lịch. |
| 7 | Thời tiết, ngân sách và hành lý | 11 | Xem dự báo thời tiết điểm đến, tổng hợp ngân sách, ghi, sửa, xóa chi tiêu và gợi ý hành lý tự động. |
| 8 | Trợ lý AI, sinh lịch và đề xuất | 13 | Trò chuyện trợ lý AI, xem lịch sử hội thoại, chạy và theo dõi sinh lịch trình nền, duyệt hoặc hoàn tác đề xuất. |
| 9 | Cộng đồng du lịch và tóm tắt AI | 10 | Xem, tạo, xóa bài viết, dùng AI tạo bản nháp tổng kết, bình luận và bình chọn bài viết hoặc bình luận. |
| 10 | Quản trị viên và giám sát AI | 18 | Quản lý tài khoản, chuyến đi, quản trị kho tri thức, trích xuất tri thức từ bài viết và thống kê công cụ AI. |

## 3.3. Thiết kế Frontend

### 3.3.1. Nguyên tắc thiết kế giao diện

- Trực quan theo dòng thời gian lịch trình kết hợp bản đồ số và biểu đồ ngân sách.
- Đáp ứng linh hoạt trên máy tính và thiết bị di động, hỗ trợ chế độ sáng/tối.
- Phản hồi trạng thái tức thì khi tải dữ liệu, báo lỗi và xác nhận các thao tác xóa.

### 3.3.2. Thiết kế các màn hình giao diện chính

#### 3.3.2.1. Giao diện "Đăng nhập, đăng ký"

Cung cấp biểu mẫu đăng nhập và đăng ký tài khoản kèm kiểm tra dữ liệu đầu vào ngay tại trình duyệt.

@fig{UI-001-auth}{Hình dung giao diện "Đăng nhập, đăng ký"}

#### 3.3.2.2. Giao diện "Danh sách chuyến đi và tạo chuyến đi"

Hiển thị các chuyến đi theo giai đoạn và tích hợp ô nhập câu mô tả tự do để AI điền sẵn biểu mẫu tạo mới.

@fig{UI-002-dashboard}{Hình dung giao diện "Danh sách chuyến đi và tạo chuyến đi"}

#### 3.3.2.3. Giao diện "Chi tiết chuyến đi"

Không gian làm việc trung tâm gồm dòng thời gian lịch trình theo ngày, dự báo thời tiết, bản đồ và khung trò chuyện trợ lý AI.

@fig{UI-003-trip-detail}{Hình dung giao diện "Chi tiết chuyến đi", trợ lý AI và thêm hoạt động"}

#### 3.3.2.4. Giao diện "Ngân sách và danh sách chuẩn bị"

Theo dõi dự toán ngân sách, chi tiêu thực tế và danh mục đồ dùng cần chuẩn bị theo nhóm.

@fig{UI-004-budget-checklist}{Hình dung giao diện "Ngân sách và danh sách chuẩn bị"}

#### 3.3.2.5. Giao diện "Khám phá địa điểm"

Tìm kiếm địa điểm du lịch, xem đánh giá, vị trí trên bản đồ và thêm nhanh vào chuyến đi hiện tại.

@fig{UI-005-places}{Hình dung giao diện "Khám phá địa điểm"}

#### 3.3.2.6. Giao diện "Cộng đồng"

Hiển thị bảng tin chia sẻ kinh nghiệm du lịch, hỗ trợ lọc tìm kiếm, bình luận, bình chọn và sao chép lịch trình.

@fig{UI-006-community}{Hình dung giao diện "Cộng đồng" và viết bài chia sẻ"}

#### 3.3.2.7. Giao diện "Quản trị hệ thống"

Bảng điều khiển dành riêng cho quản trị viên để quản lý tài khoản, chuyến đi, tri thức điểm đến và giám sát sử dụng AI.

@fig{UI-007-admin}{Hình dung giao diện "Quản trị hệ thống"}
