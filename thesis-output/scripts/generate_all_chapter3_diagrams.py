"""
Script sinh toàn bộ 38 biểu đồ cho Chương 3 (Thiết kế hệ thống TripMind)
chuẩn cấu trúc luận văn (theo mẫu NguyenThiHoaiLinh_BaoCao.pdf),
đồng bộ với use case Chương 2 và mã nguồn Spring Boot thực tế.
"""
import os
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PUML_DIR = ROOT / "diagrams" / "plantuml"
EXPORT_DIR = ROOT / "diagrams" / "export"
SCRIPTS_DIR = ROOT / "scripts"

sys.path.insert(0, str(SCRIPTS_DIR))
from render_plantuml import render_puml

PUML_DIR.mkdir(parents=True, exist_ok=True)
EXPORT_DIR.mkdir(parents=True, exist_ok=True)

# Common skinparams for consistent light-blue professional academic style
SKIN_SEQ = """skinparam shadowing false
skinparam defaultFontName Arial
skinparam defaultFontSize 11
skinparam dpi 200

skinparam sequence {
  ParticipantBackgroundColor #E1F5FE
  ParticipantBorderColor #0288D1
  ActorBackgroundColor #E1F5FE
  ActorBorderColor #0288D1
  LifeLineBorderColor #0288D1
  LifeLineBackgroundColor #E1F5FE
  ArrowColor #000000
  BoxBorderColor #000000
  GroupBorderColor #0288D1
  GroupHeaderFontColor #0288D1
}
"""

SKIN_CLS = """left to right direction
skinparam shadowing false
skinparam defaultFontName Arial
skinparam defaultFontSize 11
skinparam dpi 200
hide circle

skinparam class {
  BackgroundColor #FFFFFF
  BorderColor #0288D1
  ArrowColor #0288D1
  HeaderBackgroundColor #E1F5FE
}
"""

SKIN_ACT = """skinparam shadowing false
skinparam defaultFontName Arial
skinparam defaultFontSize 11
skinparam dpi 200

skinparam activity {
  BackgroundColor #E1F5FE
  BorderColor #0288D1
  FontSize 11
}
skinparam swimlane {
  BorderColor #000000
  TitleFontSize 12
  TitleFontColor #000000
}
skinparam arrow {
  Color #000000
}
skinparam decision {
  BackgroundColor #E1F5FE
  BorderColor #0288D1
}
"""

diagrams = {}

# ==============================================================================
# 1. KIẾN TRÚC TỔNG THỂ & ERD
# ==============================================================================
diagrams["DGM-ARC-001-tong-the.puml"] = """@startuml DGM-ARC-001-tong-the
skinparam shadowing false
skinparam defaultFontName Arial
skinparam defaultFontSize 11
skinparam dpi 200

package "Frontend (Client Side)" {
  [React 18 + Vite] as ReactApp
  [TailwindCSS & Shadcn UI] as UITheme
  [TanStack Query & State] as StateClient
}

package "Backend (Spring Boot 3.4 / Java 21)" {
  package "Presentation Layer (REST Controllers)" {
    [Auth & User Controllers] as CtrlAuth
    [Trip & Itinerary Controllers] as CtrlTrip
    [AI Assistant & Plan Controllers] as CtrlAI
    [Community & Admin Controllers] as CtrlAdmin
  }

  package "Business Logic Layer (Services)" {
    [AuthService & Security] as SvcAuth
    [TripService & ItineraryService] as SvcTrip
    [AiAssistantService & PromptEngine] as SvcAI
    [PlaceService & CommunityService] as SvcComm
  }

  package "Data Access Layer (JPA Repositories)" {
    [UserRepository, TripRepository] as RepoCore
    [ItineraryDayRepo, ActivityRepo] as RepoPlan
    [ConversationRepo, MessageRepo] as RepoAI
    [BlogPostRepo, KnowledgeRepo] as RepoComm
  }
}

package "Persistence & Caching" {
  database "PostgreSQL 17\\n(tripmind DB)" as DB
  database "Redis 8.10\\n(RateLimit & Cache)" as Redis
}

package "External Services" {
  cloud "Google Places API" as ExtPlaces
  cloud "OpenAI LLM Gateway" as ExtAI
  cloud "Open-Meteo Weather" as ExtWeather
}

ReactApp --> CtrlAuth : REST / JSON (HTTP/HTTPS)
ReactApp --> CtrlAI : SSE Streaming (text/event-stream)
CtrlAuth --> SvcAuth
CtrlTrip --> SvcTrip
CtrlAI --> SvcAI
CtrlAdmin --> SvcComm

SvcAuth --> RepoCore
SvcTrip --> RepoPlan
SvcAI --> RepoAI
SvcComm --> RepoComm

SvcAuth ..> Redis : Kiểm tra Rate Limit
RepoCore --> DB : JDBC / Hibernate
RepoPlan --> DB
RepoAI --> DB
RepoComm --> DB

SvcAI --> ExtAI : Gọi Chat Completion API
SvcTrip --> ExtWeather : Lấy dự báo thời tiết
SvcComm --> ExtPlaces : Tìm kiếm địa điểm
@enduml
"""

diagrams["DGM-ERD-001-tong-the.puml"] = """@startuml DGM-ERD-001-tong-the
skinparam linetype ortho
skinparam shadowing false
skinparam defaultFontName Arial
skinparam defaultFontSize 10
skinparam dpi 200
hide circle

skinparam class {
  BackgroundColor #FFFFFF
  BorderColor #2F5597
  ArrowColor #2F5597
  HeaderBackgroundColor #2F5597
}

entity "users" as users {
  * id : bigint <<PK>>
  --
  * email : varchar(255) <<UQ>>
  * password_hash : varchar(72)
  * name : varchar(120)
  role : varchar(16)
  is_active : boolean
  token_version : int
}

entity "user_preferences" as user_pref {
  * id : bigint <<PK>>
  --
  * user_id : bigint <<FK>>
  travel_style : varchar(16)
  budget_preference : varchar(16)
  preferences_json : jsonb
}

entity "destinations" as dests {
  * id : bigint <<PK>>
  --
  name : varchar(160)
  country : varchar(80)
  latitude : numeric
  longitude : numeric
}

entity "trips" as trips {
  * id : bigint <<PK>>
  --
  * user_id : bigint <<FK>>
  * destination_id : bigint <<FK>>
  * title : varchar(160)
  start_date : date
  end_date : date
  budget : bigint
  currency : char(3)
}

entity "itinerary_days" as days {
  * id : bigint <<PK>>
  --
  * trip_id : bigint <<FK>>
  day_number : smallint
  date : date
}

entity "activities" as acts {
  * id : bigint <<PK>>
  --
  * itinerary_day_id : bigint <<FK>>
  place_id : bigint <<FK>>
  title : varchar(200)
  start_time : time
  end_time : time
  estimated_cost : bigint
  order_index : smallint
}

entity "places" as places {
  * id : bigint <<PK>>
  --
  * provider : varchar(24)
  * external_id : varchar(255)
  name : varchar(255)
  category : varchar(64)
  rating : numeric(2,1)
}

entity "expenses" as expenses {
  * id : bigint <<PK>>
  --
  * trip_id : bigint <<FK>>
  category : varchar(16)
  amount : bigint
  expense_date : date
}

entity "trip_checklist_items" as checklist {
  * id : bigint <<PK>>
  --
  * trip_id : bigint <<FK>>
  title : varchar(120)
  category : varchar(16)
  is_done : boolean
}

entity "conversations" as convs {
  * id : bigint <<PK>>
  --
  * trip_id : bigint <<FK>>
  * user_id : bigint <<FK>>
  title : varchar(160)
}

entity "messages" as msgs {
  * id : bigint <<PK>>
  --
  * conversation_id : bigint <<FK>>
  role : varchar(16)
  content : text
}

entity "ai_proposals" as proposals {
  * id : bigint <<PK>>
  --
  * trip_id : bigint <<FK>>
  status : varchar(16)
  changes_json : jsonb
}

entity "blog_posts" as blogs {
  * id : bigint <<PK>>
  --
  * user_id : bigint <<FK>>
  trip_id : bigint <<FK>>
  title : varchar(200)
  content : text
}

entity "destination_knowledge" as know {
  * id : bigint <<PK>>
  --
  * destination_id : bigint <<FK>>
  title : varchar(200)
  content : text
  category : varchar(32)
}

users ||--o| user_pref : "1..1"
users ||--o{ trips : "1..*"
dests ||--o{ trips : "1..*"
trips ||--o{ days : "1..*"
days ||--o{ acts : "1..*"
places ||--o{ acts : "0..*"
trips ||--o{ expenses : "1..*"
trips ||--o{ checklist : "1..*"
trips ||--o{ convs : "1..*"
convs ||--o{ msgs : "1..*"
trips ||--o{ proposals : "1..*"
users ||--o{ blogs : "1..*"
dests ||--o{ know : "1..*"
@enduml
"""

# ==============================================================================
# USE CASE 1: ĐĂNG KÝ TÀI KHOẢN (UC_02)
# ==============================================================================
diagrams["DGM-ACT-001-dang-ky.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở trang đăng ký tài khoản;
:Nhập họ tên, email, mật khẩu;
:Nhấn nút "Đăng ký";

|Hệ thống|
:Tiếp nhận thông tin đăng ký;
:Kiểm tra tính hợp lệ dữ liệu;
if (Dữ liệu hợp lệ?) then (Không)
  :Thông báo lỗi định dạng;
  |Người dùng|
  :Hiển thị lỗi và yêu cầu nhập lại;
  stop
else (Có)
  |Hệ thống|
  :Kiểm tra email tồn tại trong CSDL;
  if (Email đã tồn tại?) then (Có)
    :Thông báo email đã được sử dụng;
    |Người dùng|
    :Hiển thị cảnh báo trùng email;
    stop
  else (Không)
    |Hệ thống|
    :Băm mật khẩu bảo mật (BCrypt);
    :Tạo bản ghi người dùng vai trò USER;
    :Thông báo đăng ký thành công;
    |Người dùng|
    :Chuyển hướng sang màn hình Đăng nhập;
    stop
  endif
endif
@enduml
"""

diagrams["DGM-SEQ-001-dang-ky.puml"] = SKIN_SEQ + """
actor "Người dùng" as User
boundary "DangKyUI" as UI
control "AuthController" as Ctrl
entity "iHeCSDL : IHeCSDL" as DB
entity "USERS : USERS" as Table

User -> UI : 1: Nhập họ tên, email, mật khẩu
activate UI
UI -> Ctrl : 2: register(RegisterRequest)
activate Ctrl
Ctrl -> Ctrl : 3: validateInput()
Ctrl -> DB : 4: existsByEmail(email)
activate DB
DB -> Table : 5: countByEmail(email)
activate Table
Table --> DB : 6: kết quả đếm
deactivate Table
DB --> Ctrl : 7: kết quả tồn tại
deactivate DB

alt Email đã tồn tại
  Ctrl --> UI : 8: Response(400, "Email đã được sử dụng")
  UI -> User : 9: Hiển thị thông báo trùng email
else Email chưa tồn tại
  Ctrl -> Ctrl : 10: passwordEncoder.encode(pass)
  Ctrl -> DB : 11: save(newUser)
  activate DB
  DB -> Table : 12: INSERT INTO users
  activate Table
  Table --> DB : 13: bản ghi mới
  deactivate Table
  DB --> Ctrl : 14: User entity
  deactivate DB
  Ctrl --> UI : 15: Response(201, "Đăng ký thành công")
  UI -> User : 16: Chuyển hướng sang trang Đăng nhập
end
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-CLS-001-dang-ky.puml"] = SKIN_CLS + """
class "DangKyUI" <<boundary>> {
  + hienThiFormDangKy()
  + nhapThongTin(name, email, pass)
  + thongBaoLoi(msg)
  + thongBaoThanhCong()
}

class "AuthController" <<control>> {
  + register(request : RegisterRequest) : ResponseEntity
  + validateInput(dto : RegisterRequest) : boolean
  + encodePassword(rawPass : String) : String
}

class "IHeCSDL" <<entity>> {
  + existsByEmail(email : String) : boolean
  + saveUser(user : User) : User
}

class "USERS" <<entity>> {
  - id : bigint
  - email : varchar(255)
  - password_hash : varchar(72)
  - name : varchar(120)
  - role : varchar(16)
  - is_active : boolean
  --
  + findByEmail(email : String)
  + insert(user : User)
}

DangKyUI "1" --> "1" AuthController : goiXuLy
AuthController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" USERS : truyVan
@enduml
"""

# ==============================================================================
# USE CASE 2: ĐĂNG NHẬP HỆ THỐNG (UC_02)
# ==============================================================================
diagrams["DGM-ACT-002-dang-nhap.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở màn hình đăng nhập;
:Nhập email và mật khẩu;
:Nhấn nút "Đăng nhập";

|Hệ thống|
:Tiếp nhận thông tin đăng nhập;
:Kiểm tra giới hạn tần suất đăng nhập (Redis);
if (Bị tạm khóa do sai quá số lần?) then (Có)
  :Thông báo khóa tạm thời và thời gian chờ;
  |Người dùng|
  :Hiển thị thông báo thử lại sau;
  stop
else (Không)
  |Hệ thống|
  :Tìm tài khoản theo email;
  :Đối chiếu mật khẩu băm và trạng thái tài khoản;
  if (Thông tin chính xác và đang hoạt động?) then (Không)
    :Ghi nhận số lần đăng nhập sai vào Redis;
    :Thông báo sai email hoặc mật khẩu;
    |Người dùng|
    :Hiển thị lỗi và yêu cầu nhập lại;
    stop
  else (Có)
    |Hệ thống|
    :Xóa bộ đếm đăng nhập sai;
    :Cấp mã xác thực JWT token (Access & Refresh);
    :Lưu phiên đăng nhập;
    |Người dùng|
    :Điều hướng vào Bảng điều khiển chuyến đi;
    stop
  endif
endif
@enduml
"""

diagrams["DGM-SEQ-002-dang-nhap.puml"] = SKIN_SEQ + """
actor "Người dùng" as User
boundary "DangNhapUI" as UI
control "AuthController" as Ctrl
control "RedisRateLimiter" as Redis
entity "iHeCSDL : IHeCSDL" as DB
entity "USERS : USERS" as Table

User -> UI : 1: Nhập email, mật khẩu và nhấn "Đăng nhập"
activate UI
UI -> Ctrl : 2: login(LoginRequest)
activate Ctrl
Ctrl -> Redis : 3: checkRateLimit(email, clientIp)
activate Redis
Redis --> Ctrl : 4: isAllowed (True / False)
deactivate Redis

alt Bị tạm khóa
  Ctrl --> UI : 5: Response(429, "Tài khoản bị tạm khóa 15 phút")
  UI -> User : 6: Hiển thị thông báo chờ
else Được phép
  Ctrl -> DB : 7: findByEmail(email)
  activate DB
  DB -> Table : 8: SELECT * FROM users WHERE email=?
  activate Table
  Table --> DB : 9: User record
  deactivate Table
  DB --> Ctrl : 10: User entity
  deactivate DB
  Ctrl -> Ctrl : 11: passwordEncoder.matches(pass, hash)

  alt Sai mật khẩu hoặc tài khoản bị vô hiệu hóa
    Ctrl -> Redis : 12: incrementFailureCount(email)
    Ctrl --> UI : 13: Response(401, "Sai email hoặc mật khẩu")
    UI -> User : 14: Hiển thị lỗi xác thực
  else Xác thực thành công
    Ctrl -> Redis : 15: resetFailureCount(email)
    Ctrl -> Ctrl : 16: jwtProvider.generateTokens(user)
    Ctrl --> UI : 17: Response(200, AuthResponse(jwtToken))
    UI -> User : 18: Lưu JWT và chuyển tới Dashboard
  end
end
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-CLS-002-dang-nhap.puml"] = SKIN_CLS + """
class "DangNhapUI" <<boundary>> {
  + hienThiFormDangNhap()
  + guiThongTinDangNhap(email, pass)
  + luuPhienToken(jwtToken)
  + dieuHuongDashboard()
}

class "AuthController" <<control>> {
  + login(request : LoginRequest) : ResponseEntity
  + checkCredentials(user : User, pass : String) : boolean
  + generateTokens(user : User) : AuthResponse
}

class "RedisRateLimiter" <<control>> {
  + checkRateLimit(key : String) : boolean
  + recordFailure(key : String) : void
  + clearAttempts(key : String) : void
}

class "IHeCSDL" <<entity>> {
  + findByEmail(email : String) : Optional<User>
  + updateLastLogin(userId : bigint) : void
}

class "USERS" <<entity>> {
  - id : bigint
  - email : varchar(255)
  - password_hash : varchar(72)
  - role : varchar(16)
  - is_active : boolean
  --
  + getPasswordHash()
  + getIsActive()
}

DangNhapUI "1" --> "1" AuthController : goiXuLy
AuthController "1" --> "1" RedisRateLimiter : kiemTraGioiHan
AuthController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" USERS : truyVan
@enduml
"""

# ==============================================================================
# USE CASE 3: KHÔI PHỤC MẬT KHẨU (UC_02)
# ==============================================================================
diagrams["DGM-ACT-003-khoi-phuc-mat-khau.puml"] = SKIN_ACT + """
|Người dùng|
start
:Nhấn liên kết "Quên mật khẩu?";
:Nhập email đăng ký;
:Nhấn nút "Gửi mã xác nhận";

|Hệ thống|
:Tiếp nhận yêu cầu khôi phục;
:Kiểm tra sự tồn tại của email trong hệ thống;
if (Email tồn tại?) then (Không)
  :Thông báo không tìm thấy tài khoản;
  |Người dùng|
  :Hiển thị thông báo kiểm tra lại email;
  stop
else (Có)
  |Hệ thống|
  :Tạo mã token xác thực khôi phục mật khẩu;
  :Gửi email chứa liên kết đặt lại mật khẩu;
  :Thông báo đã gửi email xác minh;
  |Người dùng|
  :Mở email và nhấp vào liên kết xác nhận;
  :Nhập mật khẩu mới và xác nhận mật khẩu;
  :Nhấn nút "Đổi mật khẩu";
  |Hệ thống|
  :Kiểm tra tính hợp lệ và thời hạn của token;
  :Băm mật khẩu mới và cập nhật vào CSDL;
  :Xóa token đã sử dụng;
  :Thông báo cập nhật mật khẩu thành công;
  |Người dùng|
  :Chuyển hướng sang màn hình Đăng nhập;
  stop
endif
@enduml
"""

diagrams["DGM-SEQ-003-khoi-phuc-mat-khau.puml"] = SKIN_SEQ + """
actor "Người dùng" as User
boundary "KhoiPhucMatKhauUI" as UI
control "AuthController" as Ctrl
control "EmailService" as Mail
entity "iHeCSDL : IHeCSDL" as DB
entity "USERS : USERS" as Table

User -> UI : 1: Nhập email và nhấn "Gửi xác nhận"
activate UI
UI -> Ctrl : 2: forgotPassword(email)
activate Ctrl
Ctrl -> DB : 3: findByEmail(email)
activate DB
DB -> Table : 4: SELECT WHERE email=?
activate Table
Table --> DB : 5: User data
deactivate Table
DB --> Ctrl : 6: Optional<User>
deactivate DB

alt Email không tồn tại
  Ctrl --> UI : 7: Response(404, "Email không tồn tại")
  UI -> User : 8: Hiển thị thông báo lỗi
else Email tồn tại
  Ctrl -> Ctrl : 9: generateResetToken()
  Ctrl -> Mail : 10: sendResetPasswordEmail(email, token)
  activate Mail
  Mail --> Ctrl : 11: Email sent
  deactivate Mail
  Ctrl --> UI : 12: Response(200, "Đã gửi email khôi phục")
  UI -> User : 13: Yêu cầu người dùng kiểm tra hòm thư
end
deactivate Ctrl

User -> UI : 14: Nhập token và mật khẩu mới
UI -> Ctrl : 15: resetPassword(token, newPassword)
activate Ctrl
Ctrl -> Ctrl : 16: validateToken(token)
Ctrl -> DB : 17: updatePassword(userId, hash)
activate DB
DB -> Table : 18: UPDATE users SET password_hash=?
activate Table
Table --> DB : 19: OK
deactivate Table
DB --> Ctrl : 20: Cập nhật thành công
deactivate DB
Ctrl --> UI : 21: Response(200, "Đặt lại mật khẩu thành công")
deactivate Ctrl
UI -> User : 22: Chuyển hướng sang trang Đăng nhập
deactivate UI
@enduml
"""

diagrams["DGM-CLS-003-khoi-phuc-mat-khau.puml"] = SKIN_CLS + """
class "KhoiPhucMatKhauUI" <<boundary>> {
  + hienThiFormQuenMatKhau()
  + guiYeuCauKhoiPhuc(email)
  + hienThiFormDatLaiMatKhau()
  + guiMatKhauMoi(token, newPass)
}

class "AuthController" <<control>> {
  + forgotPassword(email : String) : ResponseEntity
  + resetPassword(request : ResetPasswordRequest) : ResponseEntity
  + generateResetToken(userId : bigint) : String
  + validateResetToken(token : String) : boolean
}

class "EmailService" <<control>> {
  + sendResetPasswordEmail(to : String, token : String) : void
}

class "IHeCSDL" <<entity>> {
  + findByEmail(email : String) : Optional<User>
  + updatePassword(userId : bigint, newHash : String) : void
}

class "USERS" <<entity>> {
  - id : bigint
  - email : varchar(255)
  - password_hash : varchar(72)
  --
  + setPasswordHash(hash : String)
}

KhoiPhucMatKhauUI "1" --> "1" AuthController : goiXuLy
AuthController "1" --> "1" EmailService : guiEmail
AuthController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" USERS : truyVan
@enduml
"""

# ==============================================================================
# USE CASE 4: TẠO CHUYẾN ĐI MỚI (UC_03)
# ==============================================================================
diagrams["DGM-ACT-004-tao-chuyen-di.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở form "Tạo chuyến đi mới";
:Chọn điểm đến (tỉnh/thành phố);
:Chọn ngày bắt đầu và ngày kết thúc;
:Nhập số người tham gia, ngân sách dự kiến;
:Chọn phong cách du lịch;
:Nhấn nút "Khởi tạo chuyến đi";

|Hệ thống|
:Tiếp nhận thông tin chuyến đi;
:Kiểm tra tính hợp lệ dữ liệu (ngày về >= ngày đi, ngân sách > 0);
if (Dữ liệu hợp lệ?) then (Không)
  :Báo lỗi dữ liệu không hợp lệ;
  |Người dùng|
  :Hiển thị lỗi và yêu cầu chỉnh sửa;
  stop
else (Có)
  |Hệ thống|
  :Lấy thông tin điểm đến từ CSDL;
  :Khởi tạo bản ghi chuyến đi (Trips);
  :Tự động khởi tạo các ngày lịch trình rỗng (Itinerary Days);
  :Khởi tạo danh sách chuẩn bị đồ cơ bản;
  :Thông báo tạo chuyến đi thành công;
  |Người dùng|
  :Chuyển hướng vào màn hình Chi tiết lịch trình;
  stop
endif
@enduml
"""

diagrams["DGM-SEQ-004-tao-chuyen-di.puml"] = SKIN_SEQ + """
actor "Người dùng" as User
boundary "TaoChuyenDiUI" as UI
control "TripController" as Ctrl
entity "iHeCSDL : IHeCSDL" as DB
entity "TRIPS : TRIPS" as Trips
entity "ITINERARY_DAYS : DAYS" as Days

User -> UI : 1: Nhập điểm đến, ngày đi, ngày về, ngân sách
activate UI
UI -> Ctrl : 2: createTrip(CreateTripRequest)
activate Ctrl
Ctrl -> Ctrl : 3: validateDatesAndBudget()

alt Dữ liệu không hợp lệ
  Ctrl --> UI : 4: Response(400, "Ngày về phải sau ngày đi")
  UI -> User : 5: Hiển thị cảnh báo lỗi
else Dữ liệu hợp lệ
  Ctrl -> DB : 6: saveTrip(newTrip)
  activate DB
  DB -> Trips : 7: INSERT INTO trips
  activate Trips
  Trips --> DB : 8: Trip created (trip_id)
  deactivate Trips
  DB --> Ctrl : 9: Trip entity
  deactivate DB

  Ctrl -> Ctrl : 10: calculateDayRange(start, end)
  loop Từng ngày trong khoảng thời gian
    Ctrl -> DB : 11: createDay(tripId, dayIndex, date)
    activate DB
    DB -> Days : 12: INSERT INTO itinerary_days
    activate Days
    Days --> DB : 13: Day created
    deactivate Days
    DB --> Ctrl : 14: ItineraryDay entity
    deactivate DB
  end

  Ctrl --> UI : 15: Response(201, TripDetailDto)
  UI -> User : 16: Mở giao diện chi tiết chuyến đi vừa tạo
end
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-CLS-004-tao-chuyen-di.puml"] = SKIN_CLS + """
class "TaoChuyenDiUI" <<boundary>> {
  + hienThiFormTaoChuyenDi()
  + chonDiemDen(destId)
  + nhapThoiGianVaNganSach()
  + chuyenHuongChiTietChuyenDi(tripId)
}

class "TripController" <<control>> {
  + createTrip(dto : CreateTripRequest) : ResponseEntity
  + validateTripData(dto : CreateTripRequest) : boolean
  + generateEmptyDays(trip : Trip) : List<ItineraryDay>
}

class "IHeCSDL" <<entity>> {
  + saveTrip(trip : Trip) : Trip
  + saveItineraryDays(days : List<ItineraryDay>) : void
  + getDestination(id : bigint) : Destination
}

class "TRIPS" <<entity>> {
  - id : bigint
  - user_id : bigint
  - destination_id : bigint
  - title : varchar(160)
  - start_date : date
  - end_date : date
  - budget : bigint
  - travel_style : varchar(16)
  --
  + insert(trip : Trip)
}

class "ITINERARY_DAYS" <<entity>> {
  - id : bigint
  - trip_id : bigint
  - day_number : smallint
  - date : date
  --
  + insert(day : ItineraryDay)
}

TaoChuyenDiUI "1" --> "1" TripController : goiXuLy
TripController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" TRIPS : luuChuyenDi
IHeCSDL "1" --> "*" ITINERARY_DAYS : taoNgayLichTrinh
@enduml
"""

# ==============================================================================
# USE CASE 5: THÊM VÀ SẮP XẾP HOẠT ĐỘNG VÀO LỊCH TRÌNH (UC_03)
# ==============================================================================
diagrams["DGM-ACT-005-them-hoat-dong.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở giao diện chi tiết chuyến đi;
:Chọn ngày lịch trình cần chỉnh sửa;
:Chọn địa điểm từ danh sách gợi ý hoặc nhập hoạt động mới;
:Thiết lập khung giờ (bắt đầu - kết thúc) và chi phí ước tính;
:Nhấn nút "Lưu hoạt động";

|Hệ thống|
:Tiếp nhận thông tin hoạt động;
:Kiểm tra tính hợp lệ về thời gian và xung đột khung giờ;
if (Khung giờ hợp lệ?) then (Có)
  :Gán thứ tự hiển thị (order_index) trong ngày;
  :Lưu hoạt động mới vào cơ sở dữ liệu;
  :Cập nhật lại tổng chi phí dự kiến của chuyến đi;
  :Thông báo thêm hoạt động thành công;
  |Người dùng|
  :Hiển thị hoạt động mới trên dòng thời gian (Timeline);
  stop
else (Không)
  :Cảnh báo trùng lặp khung giờ hoặc thời gian sai;
  |Người dùng|
  :Hiển thị lỗi và yêu cầu điều chỉnh;
  stop
endif
@enduml
"""

diagrams["DGM-SEQ-005-them-hoat-dong.puml"] = SKIN_SEQ + """
actor "Người dùng" as User
boundary "LichTrinhUI" as UI
control "ItineraryController" as Ctrl
entity "iHeCSDL : IHeCSDL" as DB
entity "ACTIVITIES : ACT" as Acts

User -> UI : 1: Chọn ngày và nhập hoạt động (địa điểm, giờ, chi phí)
activate UI
UI -> Ctrl : 2: addActivity(dayId, ActivityRequest)
activate Ctrl
Ctrl -> Ctrl : 3: validateTimeSlot(startTime, endTime)

alt Khung giờ không hợp lệ
  Ctrl --> UI : 4: Response(400, "Thời gian không hợp lệ")
  UI -> User : 5: Hiển thị cảnh báo lỗi thời gian
else Khung giờ hợp lệ
  Ctrl -> DB : 6: getNextOrderIndex(dayId)
  activate DB
  DB -> Acts : 7: SELECT MAX(order_index) WHERE day_id=?
  activate Acts
  Acts --> DB : 8: maxIndex
  deactivate Acts
  DB --> Ctrl : 9: nextIndex = maxIndex + 1
  deactivate DB

  Ctrl -> DB : 10: saveActivity(newActivity)
  activate DB
  DB -> Acts : 11: INSERT INTO activities
  activate Acts
  Acts --> DB : 12: Activity created
  deactivate Acts
  DB --> Ctrl : 13: Activity entity
  deactivate DB

  Ctrl -> Ctrl : 14: updateTripEstimatedBudget(tripId)
  Ctrl --> UI : 15: Response(201, ActivityDto)
  UI -> User : 16: Cập nhật thẻ hoạt động trên giao diện lịch trình
end
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-CLS-005-them-hoat-dong.puml"] = SKIN_CLS + """
class "LichTrinhUI" <<boundary>> {
  + hienThiLichTrinhTheoNgay(dayId)
  + moFormThemHoatDong()
  + luuHoatDong(dto)
  + capNhatTimeline()
}

class "ItineraryController" <<control>> {
  + addActivity(dayId : bigint, dto : ActivityRequest) : ResponseEntity
  + validateTimeSlot(start : Time, end : Time) : boolean
  + reorderActivities(dayId : bigint, orders : List<bigint>) : ResponseEntity
}

class "IHeCSDL" <<entity>> {
  + getNextOrderIndex(dayId : bigint) : int
  + saveActivity(act : Activity) : Activity
  + findActivitiesByDay(dayId : bigint) : List<Activity>
}

class "ACTIVITIES" <<entity>> {
  - id : bigint
  - itinerary_day_id : bigint
  - place_id : bigint
  - title : varchar(200)
  - start_time : time
  - end_time : time
  - estimated_cost : bigint
  - order_index : smallint
  --
  + insert(act : Activity)
  + updateOrder(id : bigint, order : int)
}

LichTrinhUI "1" --> "1" ItineraryController : goiXuLy
ItineraryController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" ACTIVITIES : quanLyHoatDong
@enduml
"""

# ==============================================================================
# USE CASE 6: SINH LỊCH TRÌNH TỰ ĐỘNG BẰNG AI (UC_04)
# ==============================================================================
diagrams["DGM-ACT-006-sinh-lich-trinh-ai.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở tính năng "Sinh lịch trình tự động bằng AI";
:Chọn hồ sơ chuyến đi, sở thích (ẩm thực, văn hóa, nghỉ dưỡng);
:Nhấn nút "Yêu cầu AI lập lịch trình";

|Hệ thống|
:Thu thập dữ liệu chuyến đi và tri thức điểm đến;
:Xây dựng cấu trúc prompt nghiệp vụ chi tiết;
:Gửi yêu cầu tới mô hình AI (LLM Gateway);
:Nhận kết quả phân tích lịch trình dạng JSON từ AI;
:Kiểm tra tính hợp lệ và tối ưu cung đường di chuyển;
:Khởi tạo bản ghi đề xuất (AI Proposal);
:Tự động điền các hoạt động và phương án thay thế vào các ngày;
:Thông báo lịch trình đã được khởi tạo thành công;
|Người dùng|
:Xem trước toàn bộ lịch trình đa ngày do AI gợi ý;
stop
@enduml
"""

diagrams["DGM-SEQ-006-sinh-lich-trinh-ai.puml"] = SKIN_SEQ + """
actor "Người dùng" as User
boundary "SinhLichTrinhAIUI" as UI
control "AiTripPlannerController" as Ctrl
control "OpenAiLlmGateway" as LLM
entity "iHeCSDL : IHeCSDL" as DB
entity "AI_PROPOSALS : PROP" as Prop

User -> UI : 1: Chọn sở thích và nhấn "Sinh lịch trình"
activate UI
UI -> Ctrl : 2: generatePlan(tripId, PlanPreferencesDto)
activate Ctrl
Ctrl -> DB : 3: getTripContext(tripId)
activate DB
DB --> Ctrl : 4: TripInfo + DestinationKnowledge
deactivate DB

Ctrl -> Ctrl : 5: buildPromptWithDestinationContext()
Ctrl -> LLM : 6: callChatCompletion(structuredPrompt)
activate LLM
LLM --> Ctrl : 7: ItineraryJsonResult
deactivate LLM

Ctrl -> Ctrl : 8: validateAndParseActivities(json)
Ctrl -> DB : 9: saveProposal(tripId, proposalData)
activate DB
DB -> Prop : 10: INSERT INTO ai_proposals
activate Prop
Prop --> DB : 11: Proposal saved
deactivate Prop
DB --> Ctrl : 12: Proposal entity
deactivate DB

Ctrl -> Ctrl : 13: applyProposalToItineraryDays(tripId)
Ctrl --> UI : 14: Response(200, GeneratedPlanDto)
deactivate Ctrl
UI -> User : 15: Hiển thị lịch trình chi tiết đa ngày do AI đề xuất
deactivate UI
@enduml
"""

diagrams["DGM-CLS-006-sinh-lich-trinh-ai.puml"] = SKIN_CLS + """
class "SinhLichTrinhAIUI" <<boundary>> {
  + hienThiFormTuyChonAI()
  + guiYeuCauSinhLichTrinh()
  + hienThiKetQuaLichTrinhGoiY()
}

class "AiTripPlannerController" <<control>> {
  + generatePlan(tripId : bigint, dto : PlanPreferencesDto) : ResponseEntity
  + buildPrompt(trip : Trip, dest : Destination) : String
  + applyProposal(proposalId : bigint) : void
}

class "OpenAiLlmGateway" <<control>> {
  + chatCompletion(prompt : String) : String
  + parseJsonStructure(response : String) : GeneratedPlanDto
}

class "IHeCSDL" <<entity>> {
  + getTripById(tripId : bigint) : Trip
  + saveProposal(prop : AiProposal) : AiProposal
  + updateItinerary(days : List<ItineraryDay>) : void
}

class "AI_PROPOSALS" <<entity>> {
  - id : bigint
  - trip_id : bigint
  - status : varchar(16)
  - changes_json : jsonb
  --
  + insert(prop : AiProposal)
  + updateStatus(id : bigint, status : String)
}

SinhLichTrinhAIUI "1" --> "1" AiTripPlannerController : goiXuLy
AiTripPlannerController "1" --> "1" OpenAiLlmGateway : goiModelAI
AiTripPlannerController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" AI_PROPOSALS : luuDeXuat
@enduml
"""

# ==============================================================================
# USE CASE 7: TRÒ CHUYỆN VỚI TRỢ LÝ AI VÀ ÁP DỤNG ĐỀ XUẤT (UC_04)
# ==============================================================================
diagrams["DGM-ACT-007-tro-ly-ai.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở cửa sổ chat với Trợ lý AI du lịch;
:Nhập tin nhắn yêu cầu (ví dụ: "Gợi ý quán ăn trưa ngày 2");
:Nhấn nút "Gửi";

|Hệ thống|
:Lưu tin nhắn người dùng vào CSDL;
:Thu thập ngữ cảnh chuyến đi và lịch sử hội thoại;
:Gửi truy vấn tới dịch vụ LLM qua giao thức SSE Streaming;
:Truy xuất công cụ hỗ trợ (tìm địa điểm, dự báo thời tiết);
:Truyền luồng câu trả lời từng từ về giao diện;
if (Câu trả lời có kèm đề xuất sửa lịch trình?) then (Có)
  :Tạo bản ghi đề xuất thay đổi (AI Proposal);
  :Hiển thị nút "Xem & Áp dụng đề xuất";
  |Người dùng|
  :Xem chi tiết các thay đổi được đề xuất;
  :Nhấn nút "Áp dụng vào lịch trình";
  |Hệ thống|
  :Cập nhật các hoạt động mới vào lịch trình chuyến đi;
  :Đánh dấu đề xuất là "Đã áp dụng" (APPLIED);
  |Người dùng|
  :Lịch trình được cập nhật ngay lập tức;
  stop
else (Không)
  |Người dùng|
  :Đọc thông tin tư vấn và tiếp tục trò chuyện;
  stop
endif
@enduml
"""

diagrams["DGM-SEQ-007-tro-ly-ai.puml"] = SKIN_SEQ + """
actor "Người dùng" as User
boundary "TroLyAiUI" as UI
control "AiChatAssistantController" as Ctrl
control "OpenAiLlmGateway" as LLM
entity "iHeCSDL : IHeCSDL" as DB
entity "MESSAGES : MSG" as Msg

User -> UI : 1: Nhập tin nhắn hỏi trợ lý AI
activate UI
UI -> Ctrl : 2: streamChat(convId, userMessage) [SSE]
activate Ctrl

Ctrl -> DB : 3: saveMessage(convId, "USER", text)
activate DB
DB -> Msg : 4: INSERT INTO messages
activate Msg
Msg --> DB : 5: Message saved
deactivate Msg
DB --> Ctrl : 6: Message entity
deactivate DB

Ctrl -> Ctrl : 7: buildContextualMessages()
Ctrl -> LLM : 8: streamChatCompletion(context)
activate LLM
loop Nhận từng chunk token qua SSE
  LLM --> Ctrl : 9: text_chunk
  Ctrl --> UI : 10: data: {"chunk": "..."}
  UI -> User : 11: Hiển thị văn bản mượt mà
end
deactivate LLM

Ctrl -> DB : 12: saveMessage(convId, "ASSISTANT", fullReply)
activate DB
DB -> Msg : 13: INSERT INTO messages
activate Msg
Msg --> DB : 14: Saved
deactivate Msg
DB --> Ctrl : 15: OK
deactivate DB

Ctrl --> UI : 16: data: [DONE]
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-CLS-007-tro-ly-ai.puml"] = SKIN_CLS + """
class "TroLyAiUI" <<boundary>> {
  + hienThiHopThoaiChat()
  + guiTinNhan(text)
  + nhanSSEChunk(chunk)
  + hienThiDeXuatThayDoi()
}

class "AiChatAssistantController" <<control>> {
  + streamChat(convId : bigint, dto : ChatDto) : SseEmitter
  + executeToolCalls(toolCall : ToolCall) : String
  + saveProposalIfAny(content : String) : void
}

class "OpenAiLlmGateway" <<control>> {
  + streamChat(messages : List<Message>) : Flux<String>
}

class "IHeCSDL" <<entity>> {
  + saveMessage(msg : Message) : Message
  + getRecentMessages(convId : bigint) : List<Message>
  + getTripContext(tripId : bigint) : Trip
}

class "MESSAGES" <<entity>> {
  - id : bigint
  - conversation_id : bigint
  - role : varchar(16)
  - content : text
  --
  + insert(msg : Message)
}

TroLyAiUI "1" --> "1" AiChatAssistantController : ketNoiSSE
AiChatAssistantController "1" --> "1" OpenAiLlmGateway : streamingAI
AiChatAssistantController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" MESSAGES : luuTinNhan
@enduml
"""

# ==============================================================================
# USE CASE 8: QUẢN LÝ CHI TIÊU CHUYẾN ĐI (UC_05)
# ==============================================================================
diagrams["DGM-ACT-008-chi-tieu.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở tab "Quản lý ngân sách & Chi tiêu";
:Xem thống kê tổng quan ngân sách và biểu đồ phân bổ;
:Nhấn nút "Thêm khoản chi tiêu";
:Nhập số tiền, phân loại (ăn uống, đi lại, lưu trú, vé vào cổng);
:Gắn với hoạt động lịch trình cụ thể (tùy chọn) và ngày chi;
:Nhấn nút "Lưu chi tiêu";

|Hệ thống|
:Tiếp nhận thông tin chi tiêu;
:Kiểm tra tính hợp lệ số tiền (tiền > 0);
if (Số tiền hợp lệ?) then (Có)
  :Lưu bản ghi chi tiêu vào CSDL;
  :Tính toán lại tổng tiền đã chi và ngân sách còn lại;
  if (Tổng chi vượt quá ngân sách ban đầu?) then (Có)
    :Đánh dấu cảnh báo "Vượt hạn mức ngân sách";
  else (Không)
    :Đánh dấu trạng thái "Trong hạn mức";
  endif
  :Cập nhật biểu đồ thống kê cơ cấu chi tiêu;
  :Thông báo lưu chi tiêu thành công;
  |Người dùng|
  :Hiển thị khoản chi mới và biểu đồ ngân sách cập nhật;
  stop
else (Không)
  :Báo lỗi số tiền không hợp lệ;
  |Người dùng|
  :Yêu cầu người dùng nhập lại;
  stop
endif
@enduml
"""

diagrams["DGM-SEQ-008-chi-tieu.puml"] = SKIN_SEQ + """
actor "Người dùng" as User
boundary "QuanLyChiTieuUI" as UI
control "ExpenseController" as Ctrl
entity "iHeCSDL : IHeCSDL" as DB
entity "EXPENSES : EXP" as Exp

User -> UI : 1: Nhập khoản chi (số tiền, danh mục, ngày)
activate UI
UI -> Ctrl : 2: addExpense(tripId, ExpenseRequest)
activate Ctrl
Ctrl -> Ctrl : 3: validateAmount(amount)

alt Số tiền không hợp lệ
  Ctrl --> UI : 4: Response(400, "Số tiền phải lớn hơn 0")
  UI -> User : 5: Hiển thị thông báo lỗi số tiền
else Số tiền hợp lệ
  Ctrl -> DB : 6: saveExpense(newExpense)
  activate DB
  DB -> Exp : 7: INSERT INTO expenses
  activate Exp
  Exp --> DB : 8: Expense created
  deactivate Exp
  DB --> Ctrl : 9: Expense entity
  deactivate DB

  Ctrl -> DB : 10: getBudgetSummary(tripId)
  activate DB
  DB --> Ctrl : 11: totalBudget, totalSpent
  deactivate DB

  Ctrl -> Ctrl : 12: calculateRemainingAndAlert(totalBudget, totalSpent)
  Ctrl --> UI : 13: Response(201, ExpenseSummaryDto)
  UI -> User : 14: Cập nhật danh sách chi tiêu và thanh tiến độ ngân sách
end
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-CLS-008-chi-tieu.puml"] = SKIN_CLS + """
class "QuanLyChiTieuUI" <<boundary>> {
  + hienThiTongQuanNganSach()
  + moModalThemChiTieu()
  + guiThongTinChiTieu()
  + capNhatBieuDoPhanBo()
}

class "ExpenseController" <<control>> {
  + addExpense(tripId : bigint, dto : ExpenseRequest) : ResponseEntity
  + getExpenseSummary(tripId : bigint) : ResponseEntity
  + deleteExpense(id : bigint) : ResponseEntity
}

class "IHeCSDL" <<entity>> {
  + saveExpense(exp : Expense) : Expense
  + getExpensesByTrip(tripId : bigint) : List<Expense>
  + sumAmountByTrip(tripId : bigint) : bigint
}

class "EXPENSES" <<entity>> {
  - id : bigint
  - trip_id : bigint
  - category : varchar(16)
  - amount : bigint
  - expense_date : date
  --
  + insert(exp : Expense)
  + deleteById(id : bigint)
}

QuanLyChiTieuUI "1" --> "1" ExpenseController : goiXuLy
ExpenseController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" EXPENSES : quanLyChiTieu
@enduml
"""

# ==============================================================================
# USE CASE 9: QUẢN LÝ DANH MỤC CHUẨN BỊ HÀNH LÝ (UC_05)
# ==============================================================================
diagrams["DGM-ACT-009-chuan-bi-hanh-ly.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở tab "Danh sách chuẩn bị hành lý";
:Xem các đồ dùng được phân nhóm (giấy tờ, quần áo, thiết bị điện tử, y tế);
if (Sử dụng tính năng gợi ý từ AI theo thời tiết?) then (Có)
  |Hệ thống|
  :Lấy dự báo thời tiết tại điểm đến trong thời gian đi;
  :Gợi ý danh sách đồ dùng phù hợp (áo ấm, ô, kem chống nắng);
  :Hiển thị các mục gợi ý;
  |Người dùng|
  :Chọn và thêm các mục gợi ý vào danh sách;
else (Không)
  |Người dùng|
  :Tự nhập tên đồ dùng cần chuẩn bị;
  :Chọn danh mục phân loại;
endif
:Nhấn lưu mục chuẩn bị;

|Hệ thống|
:Lưu mục hành lý mới vào CSDL;
|Người dùng|
:Tích chọn hoàn thành khi đã đóng gói đồ;
|Hệ thống|
:Cập nhật trạng thái đã chuẩn bị (is_done = true);
:Tính toán lại tỷ lệ hoàn thành (%);
|Người dùng|
:Xem thanh tiến độ đóng gói hành lý cập nhật;
stop
@enduml
"""

diagrams["DGM-SEQ-009-chuan-bi-hanh-ly.puml"] = SKIN_SEQ + """
actor "Người dùng" as User
boundary "ChecklistUI" as UI
control "ChecklistController" as Ctrl
entity "iHeCSDL : IHeCSDL" as DB
entity "TRIP_CHECKLIST_ITEMS : ITEMS" as Items

User -> UI : 1: Nhập tên đồ dùng và danh mục
activate UI
UI -> Ctrl : 2: addItem(tripId, ChecklistItemRequest)
activate Ctrl
Ctrl -> DB : 3: saveItem(newItem)
activate DB
DB -> Items : 4: INSERT INTO trip_checklist_items
activate Items
Items --> DB : 5: Item created
deactivate Items
DB --> Ctrl : 6: ChecklistItem entity
deactivate DB

Ctrl --> UI : 7: Response(201, ChecklistItemDto)
UI -> User : 8: Hiển thị đồ dùng mới trong danh sách

User -> UI : 9: Nhấn checkbox hoàn thành đồ dùng
UI -> Ctrl : 10: toggleItem(itemId, isDone)
Ctrl -> DB : 11: updateStatus(itemId, isDone)
activate DB
DB -> Items : 12: UPDATE trip_checklist_items SET is_done=?
activate Items
Items --> DB : 13: Updated
deactivate Items
DB --> Ctrl : 14: OK
deactivate DB

Ctrl -> DB : 15: getProgress(tripId)
activate DB
DB --> Ctrl : 16: doneCount, totalCount
deactivate DB
Ctrl --> UI : 17: Response(200, ProgressDto)
deactivate Ctrl
UI -> User : 18: Cập nhật tỷ lệ % đóng gói hành lý
deactivate UI
@enduml
"""

diagrams["DGM-CLS-009-chuan-bi-hanh-ly.puml"] = SKIN_CLS + """
class "ChecklistUI" <<boundary>> {
  + hienThiDanhSachHanhLy()
  + themDoDungMoi()
  + tickHoanThanh(itemId)
  + capNhatTyLeHoanThanh()
}

class "ChecklistController" <<control>> {
  + addItem(tripId : bigint, dto : ChecklistItemRequest) : ResponseEntity
  + toggleItem(itemId : bigint, status : boolean) : ResponseEntity
  + generateAiSuggestions(tripId : bigint) : ResponseEntity
}

class "IHeCSDL" <<entity>> {
  + saveItem(item : TripChecklistItem) : TripChecklistItem
  + updateItemStatus(itemId : bigint, status : boolean) : void
  + getItemsByTrip(tripId : bigint) : List<TripChecklistItem>
}

class "TRIP_CHECKLIST_ITEMS" <<entity>> {
  - id : bigint
  - trip_id : bigint
  - title : varchar(120)
  - category : varchar(16)
  - is_done : boolean
  --
  + insert(item : TripChecklistItem)
  + updateStatus(id : bigint, isDone : boolean)
}

ChecklistUI "1" --> "1" ChecklistController : goiXuLy
ChecklistController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" TRIP_CHECKLIST_ITEMS : quanLyHanhLy
@enduml
"""

# ==============================================================================
# USE CASE 10: KHÁM PHÁ VÀ LƯU ĐỊA ĐIỂM DU LỊCH (UC_01)
# ==============================================================================
diagrams["DGM-ACT-010-kham-pha-dia-diem.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở trang "Khám phá địa điểm";
:Nhập từ khóa tìm kiếm (tên địa danh, quán ăn, khách sạn);
:Chọn bộ lọc theo điểm đến, danh mục và mức giá;
:Nhấn nút "Tìm kiếm";

|Hệ thống|
:Tiếp nhận điều kiện tìm kiếm;
:Truy vấn danh sách địa điểm trong CSDL;
if (Dữ liệu địa phương chưa đủ?) then (Có)
  :Gọi dịch vụ Google Places API bổ sung;
  :Lưu thông tin địa điểm mới vào CSDL cục bộ;
else (Không)
endif
:Hiển thị danh sách kết quả kèm đánh giá, hình ảnh và tọa độ;

|Người dùng|
:Xem chi tiết một địa điểm;
:Nhấn nút "Lưu vào danh sách yêu thích" hoặc "Thêm vào chuyến đi";

|Hệ thống|
:Lưu liên kết địa điểm yêu thích vào tài khoản người dùng;
:Thông báo lưu địa điểm thành công;
|Người dùng|
:Biểu tượng trái tim được đánh dấu kích hoạt;
stop
@enduml
"""

diagrams["DGM-SEQ-010-kham-pha-dia-diem.puml"] = SKIN_SEQ + """
actor "Người dùng" as User
boundary "KhamPhaDiaDiemUI" as UI
control "PlaceController" as Ctrl
control "GooglePlacesClient" as ExtAPI
entity "iHeCSDL : IHeCSDL" as DB
entity "PLACES : PLACES" as Places
entity "SAVED_PLACES : SAVED" as Saved

User -> UI : 1: Nhập từ khóa, bộ lọc và tìm kiếm
activate UI
UI -> Ctrl : 2: searchPlaces(keyword, category, destId)
activate Ctrl
Ctrl -> DB : 3: findLocalPlaces(keyword, category)
activate DB
DB -> Places : 4: SELECT WHERE name ILIKE ?
activate Places
Places --> DB : 5: Local records
deactivate Places
DB --> Ctrl : 6: List<Place>
deactivate DB

opt Kết quả cục bộ ít (< 5 địa điểm)
  Ctrl -> ExtAPI : 7: searchNearby(keyword, lat, lng)
  activate ExtAPI
  ExtAPI --> Ctrl : 8: External Places JSON
  deactivate ExtAPI
  Ctrl -> DB : 9: saveBatch(newPlaces)
  activate DB
  DB -> Places : 10: INSERT INTO places
  activate Places
  Places --> DB : 11: Saved
  deactivate Places
  DB --> Ctrl : 12: List<Place>
  deactivate DB
end

Ctrl --> UI : 13: Response(200, List<PlaceSummaryDto>)
UI -> User : 14: Hiển thị danh sách thẻ địa điểm kèm ảnh và rating

User -> UI : 15: Nhấn nút "Lưu địa điểm"
UI -> Ctrl : 16: saveFavorite(userId, placeId)
Ctrl -> DB : 17: saveSavedPlace(userId, placeId)
activate DB
DB -> Saved : 18: INSERT INTO saved_places
activate Saved
Saved --> DB : 19: OK
deactivate Saved
DB --> Ctrl : 20: SavedPlace entity
deactivate DB
Ctrl --> UI : 21: Response(200, "Đã lưu vào danh sách yêu thích")
deactivate Ctrl
UI -> User : 22: Đổi trạng thái nút Lưu thành "Đã lưu"
deactivate UI
@enduml
"""

diagrams["DGM-CLS-010-kham-pha-dia-diem.puml"] = SKIN_CLS + """
class "KhamPhaDiaDiemUI" <<boundary>> {
  + hienThiThanhTimKiemVaBoLoc()
  + hienThiDanhSachDiaDiem(places)
  + xemChiTietDiaDiem(placeId)
  + luuDiaDiemYeuThich(placeId)
}

class "PlaceController" <<control>> {
  + searchPlaces(query : String, cat : String) : ResponseEntity
  + getPlaceDetail(id : bigint) : ResponseEntity
  + saveFavorite(userId : bigint, placeId : bigint) : ResponseEntity
}

class "GooglePlacesClient" <<control>> {
  + searchNearby(kw : String, lat : double, lng : double) : List<PlaceDto>
  + fetchPlaceDetails(placeId : String) : PlaceDetailDto
}

class "IHeCSDL" <<entity>> {
  + searchPlaces(query : String) : List<Place>
  + savePlace(place : Place) : Place
  + saveSavedPlace(userId : bigint, placeId : bigint) : void
}

class "PLACES" <<entity>> {
  - id : bigint
  - provider : varchar(24)
  - external_id : varchar(255)
  - name : varchar(255)
  - category : varchar(64)
  - rating : numeric(2,1)
  --
  + findByName(name : String)
  + insert(place : Place)
}

class "SAVED_PLACES" <<entity>> {
  - id : bigint
  - user_id : bigint
  - place_id : bigint
  --
  + insert(fav : SavedPlace)
}

KhamPhaDiaDiemUI "1" --> "1" PlaceController : goiXuLy
PlaceController "1" --> "1" GooglePlacesClient : goiDichVuNgoai
PlaceController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" PLACES : timKiem
IHeCSDL "1" --> "*" SAVED_PLACES : luuYeuThich
@enduml
"""

# ==============================================================================
# USE CASE 11: CHIA SẺ BÀI VIẾT CỘNG ĐỒNG (UC_01)
# ==============================================================================
diagrams["DGM-ACT-011-cong-dong.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở mục "Cộng đồng du lịch";
:Xem danh sách bài viết chia sẻ kinh nghiệm;
:Nhấn nút "Tạo bài viết mới";
:Nhập tiêu đề, nội dung kinh nghiệm du lịch;
:Gắn liên kết với chuyến đi thực tế đã hoàn thành;
:Nhấn nút "Đăng bài";

|Hệ thống|
:Tiếp nhận bài viết chia sẻ;
:Kiểm tra nội dung bài viết và độ dài tối thiểu;
if (Nội dung hợp lệ?) then (Có)
  :Lưu bài viết mới vào CSDL;
  :Thông báo đăng bài thành công;
  |Người dùng|
  :Bài viết xuất hiện trên Bảng tin cộng đồng;
  :Người dùng khác xem bài viết và gửi bình luận / thả tim;
  |Hệ thống|
  :Lưu bình luận và cập nhật số lượt tương tác;
  stop
else (Không)
  :Báo lỗi tiêu đề hoặc nội dung còn thiếu;
  |Người dùng|
  :Yêu cầu bổ sung nội dung;
  stop
endif
@enduml
"""

diagrams["DGM-SEQ-011-cong-dong.puml"] = SKIN_SEQ + """
actor "Người dùng" as User
boundary "CongDongUI" as UI
control "CommunityPostController" as Ctrl
entity "iHeCSDL : IHeCSDL" as DB
entity "BLOG_POSTS : POSTS" as Posts
entity "BLOG_COMMENTS : CMTS" as Comments

User -> UI : 1: Soạn tiêu đề, nội dung và nhấn "Đăng bài"
activate UI
UI -> Ctrl : 2: createPost(userId, CreatePostRequest)
activate Ctrl
Ctrl -> Ctrl : 3: validatePostContent()

alt Nội dung không hợp lệ
  Ctrl --> UI : 4: Response(400, "Nội dung bài viết không được để trống")
  UI -> User : 5: Báo lỗi yêu cầu hoàn thiện
else Hợp lệ
  Ctrl -> DB : 6: savePost(newPost)
  activate DB
  DB -> Posts : 7: INSERT INTO blog_posts
  activate Posts
  Posts --> DB : 8: Post created
  deactivate Posts
  DB --> Ctrl : 9: BlogPost entity
  deactivate DB
  Ctrl --> UI : 10: Response(201, PostDetailDto)
  UI -> User : 11: Hiển thị bài viết trên Bảng tin
end
deactivate Ctrl

User -> UI : 12: Nhập bình luận vào bài viết
UI -> Ctrl : 13: addComment(postId, CommentRequest)
activate Ctrl
Ctrl -> DB : 14: saveComment(newComment)
activate DB
DB -> Comments : 15: INSERT INTO blog_comments
activate Comments
Comments --> DB : 16: Comment created
deactivate Comments
DB --> Ctrl : 17: Comment entity
deactivate DB
Ctrl --> UI : 18: Response(201, CommentDto)
deactivate Ctrl
UI -> User : 19: Hiển thị bình luận mới ngay dưới bài viết
deactivate UI
@enduml
"""

diagrams["DGM-CLS-011-cong-dong.puml"] = SKIN_CLS + """
class "CongDongUI" <<boundary>> {
  + hienThiBangTin()
  + moFormDangBai()
  + guiBaiViet()
  + guiBinhLuan(postId, cmt)
}

class "CommunityPostController" <<control>> {
  + createPost(dto : CreatePostRequest) : ResponseEntity
  + addComment(postId : bigint, dto : CommentRequest) : ResponseEntity
  + upvotePost(postId : bigint) : ResponseEntity
}

class "IHeCSDL" <<entity>> {
  + savePost(post : BlogPost) : BlogPost
  + saveComment(cmt : BlogComment) : BlogComment
  + getPosts(page : int) : List<BlogPost>
}

class "BLOG_POSTS" <<entity>> {
  - id : bigint
  - user_id : bigint
  - trip_id : bigint
  - title : varchar(200)
  - content : text
  --
  + insert(post : BlogPost)
  + findById(id : bigint)
}

class "BLOG_COMMENTS" <<entity>> {
  - id : bigint
  - post_id : bigint
  - user_id : bigint
  - content : text
  --
  + insert(cmt : BlogComment)
}

CongDongUI "1" --> "1" CommunityPostController : goiXuLy
CommunityPostController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" BLOG_POSTS : quanLyBaiViet
IHeCSDL "1" --> "*" BLOG_COMMENTS : quanLyBinhLuan
@enduml
"""

# ==============================================================================
# USE CASE 12: QUẢN TRỊ HỆ THỐNG VÀ KIỂM DUYỆT (UC_06)
# ==============================================================================
diagrams["DGM-ACT-012-quan-tri.puml"] = SKIN_ACT + """
|Quản trị viên|
start
:Đăng nhập vào Bảng điều khiển quản trị (Admin Portal);
:Xem thống kê tổng quan hệ thống (số người dùng, chuyến đi, bài viết);
:Chọn quản lý người dùng hoặc kiểm duyệt tri thức điểm đến;
if (Chọn quản lý tài khoản người dùng?) then (Có)
  :Tìm kiếm tài khoản theo email;
  :Thực hiện khóa hoặc mở khóa tài khoản;
  |Hệ thống|
  :Cập nhật trạng thái is_active và tăng token_version;
  :Thu hồi hiệu lực tất cả phiên làm việc hiện tại;
  :Thông báo thay đổi trạng thái thành công;
else (Không)
  |Quản trị viên|
  :Xem các mục tri thức điểm đến mới;
  :Biên tập nội dung hoặc phê duyệt công khai;
  |Hệ thống|
  :Lưu tri thức điểm đến được duyệt vào CSDL;
  :Cập nhật vector dữ liệu phục vụ trợ lý AI;
  :Thông báo phê duyệt thành công;
endif
|Quản trị viên|
:Xem bảng dữ liệu đã được cập nhật;
stop
@enduml
"""

diagrams["DGM-SEQ-012-quan-tri.puml"] = SKIN_SEQ + """
actor "Quản trị viên" as Admin
boundary "QuanTriUI" as UI
control "AdminController" as Ctrl
entity "iHeCSDL : IHeCSDL" as DB
entity "USERS : USERS" as Users
entity "DESTINATION_KNOWLEDGE : KNOW" as Know

Admin -> UI : 1: Chọn khóa tài khoản người dùng vi phạm
activate UI
UI -> Ctrl : 2: toggleUserStatus(userId, isActive=False)
activate Ctrl
Ctrl -> DB : 3: updateUserStatus(userId, False)
activate DB
DB -> Users : 4: UPDATE users SET is_active=False, token_version=token_version+1
activate Users
Users --> DB : 5: Updated
deactivate Users
DB --> Ctrl : 6: User updated
deactivate DB
Ctrl --> UI : 7: Response(200, "Đã khóa tài khoản thành công")
UI -> Admin : 8: Cập nhật nhãn trạng thái tài khoản là "Đã khóa"

Admin -> UI : 9: Phê duyệt mục tri thức điểm đến
UI -> Ctrl : 10: approveKnowledge(knowledgeId)
Ctrl -> DB : 11: updateKnowledgeStatus(knowledgeId, "APPROVED")
activate DB
DB -> Know : 12: UPDATE destination_knowledge SET status='APPROVED'
activate Know
Know --> DB : 13: Updated
deactivate Know
DB --> Ctrl : 14: Knowledge entity
deactivate DB
Ctrl --> UI : 15: Response(200, "Đã phê duyệt tri thức điểm đến")
deactivate Ctrl
UI -> Admin : 16: Hiển thị trạng thái "Đã duyệt"
deactivate UI
@enduml
"""

diagrams["DGM-CLS-012-quan-tri.puml"] = SKIN_CLS + """
class "QuanTriUI" <<boundary>> {
  + hienThiThongKeTongQuan()
  + hienThiDanhSachNguoiDung()
  + khoaMoKhoaTaiKhoan(userId)
  + pheDuyetTriThucDiemDen(kId)
}

class "AdminController" <<control>> {
  + getSystemStats() : ResponseEntity
  + toggleUserStatus(userId : bigint, active : boolean) : ResponseEntity
  + approveKnowledge(id : bigint) : ResponseEntity
}

class "IHeCSDL" <<entity>> {
  + updateUserStatus(userId : bigint, active : boolean) : void
  + updateKnowledgeStatus(id : bigint, status : String) : void
  + getAdminStats() : AdminStatsDto
}

class "USERS" <<entity>> {
  - id : bigint
  - email : varchar(255)
  - is_active : boolean
  - token_version : int
  --
  + updateStatus(id : bigint, active : boolean)
}

class "DESTINATION_KNOWLEDGE" <<entity>> {
  - id : bigint
  - destination_id : bigint
  - title : varchar(200)
  - status : varchar(16)
  --
  + updateStatus(id : bigint, status : String)
}

QuanTriUI "1" --> "1" AdminController : goiXuLy
AdminController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" USERS : quanLyNguoiDung
IHeCSDL "1" --> "*" DESTINATION_KNOWLEDGE : quanLyTriThuc
@enduml
"""

# ==============================================================================
# WRITE FILES AND RENDER
# ==============================================================================
def write_and_render_all():
    print(f"Total diagrams to write: {len(diagrams)}")
    for filename, content in diagrams.items():
        puml_path = PUML_DIR / filename
        with open(puml_path, "w", encoding="utf-8") as f:
            f.write(content.strip())
        print(f"Wrote {filename}")

    # Render in parallel
    png_tasks = []
    for filename in diagrams.keys():
        png_name = filename.replace(".puml", ".png")
        puml_path = str(PUML_DIR / filename)
        png_path = str(EXPORT_DIR / png_name)
        png_tasks.append((puml_path, png_path))

    print(f"Starting parallel rendering of {len(png_tasks)} diagrams...")
    with ThreadPoolExecutor(max_workers=8) as executor:
        results = list(executor.map(lambda t: render_puml(t[0], t[1]), png_tasks))

    success_count = sum(1 for r in results if r)
    print(f"Successfully rendered {success_count}/{len(png_tasks)} diagrams to PNG!")

if __name__ == "__main__":
    write_and_render_all()
