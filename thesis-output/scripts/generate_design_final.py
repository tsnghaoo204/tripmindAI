"""
Script sinh toàn bộ biểu đồ cho Chương 3 theo đúng yêu cầu:
1. Cấu trúc Chương 3: ERD và mô tả DB theo chuẩn mẫu mới.
2. Giữ nguyên 7 chức năng gốc của TripMind (3.2.1 đến 3.2.7), không tách lý thuyết use case.
3. Biểu đồ tuần tự:
   - Entity là tên bảng: :USERS, :TRIPS, :ACTIVITIES,...
   - Controller là tên controller trong code: :AuthController, :TripController,...
   - Actor -> UI: thao tác người dùng, KHÔNG CÓ operator ()
   - UI -> Controller & Controller -> Entity: có operator () chuẩn xác, đồng nhất hàm trên toàn bộ hệ thống.
   - Không rút gọn nhét 1 trang; chia/cắt làm 3 phần (p1, p2, p3) để khi chèn vào Word to, rõ, dễ đọc.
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
# KIẾN TRÚC & ERD TỔNG THỂ
# ==============================================================================
diagrams["DGM-ARC-001-tong-the.puml"] = """@startuml DGM-ARC-001-tong-the
skinparam shadowing false
skinparam defaultFontName Arial
skinparam defaultFontSize 11
skinparam dpi 200

package "Frontend (Client Side)" {
  [React 18 + Vite] as ReactApp
  [TailwindCSS & Shadcn UI] as UITheme
  [TanStack Query & Client State] as StateClient
}

package "Backend (Spring Boot 3.4 / Java 21)" {
  package "Presentation Layer (REST Controllers)" {
    [AuthController] as CtrlAuth
    [TripController, ItineraryController] as CtrlTrip
    [AiTripPlannerController, AiChatAssistantController] as CtrlAI
    [CommunityPostController, AdminController] as CtrlAdmin
  }

  package "Business Logic Layer (Services)" {
    [AuthService & Security] as SvcAuth
    [TripService & ItineraryService] as SvcTrip
    [AiTripPlannerService & AiAssistantService] as SvcAI
    [PlaceService & CommunityService] as SvcComm
  }

  package "Data Access Layer (JPA Repositories)" {
    [UserRepository, TripRepository] as RepoCore
    [ItineraryDayRepo, ActivityRepo] as RepoPlan
    [ConversationRepo, MessageRepo, ProposalRepo] as RepoAI
    [BlogPostRepo, DestinationKnowledgeRepo] as RepoComm
  }
}

package "Persistence & Caching" {
  database "PostgreSQL 17\\n(tripmind DB)" as DB
  database "Redis 8.10\\n(RateLimit & Cache)" as Redis
}

package "External Services" {
  cloud "Google Places API" as ExtPlaces
  cloud "OpenAI LLM Gateway" as ExtAI
  cloud "Open-Meteo Weather API" as ExtWeather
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

SvcAI --> ExtAI : Gửi prompt & nhận JSON / SSE
SvcTrip --> ExtWeather : Lấy thông tin thời tiết
SvcComm --> ExtPlaces : Tìm kiếm địa điểm du lịch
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
# 3.2.1. CHỨC NĂNG "XÁC THỰC NGƯỜI DÙNG"
# ==============================================================================
diagrams["DGM-ACT-001-xac-thuc.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở màn hình xác thực;
if (Chọn Đăng ký hay Đăng nhập?) then (Đăng ký)
  :Nhập họ tên, email, mật khẩu;
  :Nhấn nút "Đăng ký";
  |Hệ thống|
  :Kiểm tra định dạng dữ liệu;
  :Kiểm tra email tồn tại trong CSDL;
  if (Email hợp lệ và chưa tồn tại?) then (Có)
    :Băm mật khẩu bằng BCrypt;
    :Lưu tài khoản mới với vai trò USER;
    :Thông báo đăng ký thành công;
    |Người dùng|
    :Chuyển sang biểu mẫu Đăng nhập;
  else (Không)
    :Thông báo lỗi dữ liệu hoặc trùng email;
    |Người dùng|
    :Yêu cầu chỉnh sửa thông tin;
    stop
  endif
else (Đăng nhập)
endif

|Người dùng|
:Nhập email và mật khẩu;
:Nhấn nút "Đăng nhập";

|Hệ thống|
:Kiểm tra số lần đăng nhập sai (Redis);
if (Bị khóa tạm thời?) then (Có)
  :Thông báo tạm khóa và thời gian chờ;
  |Người dùng|
  :Hiển thị lỗi và yêu cầu chờ;
  stop
else (Không)
  |Hệ thống|
  :Tìm tài khoản và đối chiếu mật khẩu;
  if (Thông tin chính xác?) then (Có)
    :Xóa bộ đếm số lần sai trong Redis;
    :Cấp mã xác thực JWT token;
    |Người dùng|
    :Lưu token và chuyển hướng tới Dashboard;
    stop
  else (Không)
    :Tăng bộ đếm sai trong Redis;
    :Thông báo sai email hoặc mật khẩu;
    |Người dùng|
    :Hiển thị lỗi xác thực;
    stop
  endif
endif
@enduml
"""

# Cắt Sequence làm 3 phần
diagrams["DGM-SEQ-001-xac-thuc-p1.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":XacThucUI" as UI
control ":AuthController" as Ctrl
entity ":USERS" as Table

User -> UI : 1: Chọn "Đăng ký" và nhập họ tên, email, mật khẩu
activate UI
UI -> Ctrl : 2: guiYeuCauDangKy(hoTen, email, matKhau)
activate Ctrl
Ctrl -> Ctrl : 3: kiemTraDinhDang(email, matKhau)
Ctrl -> Table : 4: timTheoEmail(email)
activate Table
Table --> Ctrl : 5: traVeKetQua
deactivate Table

alt Email đã tồn tại
  Ctrl --> UI : 6: thongBaoLoi("Email đã được sử dụng")
  UI -> User : 7: Hiển thị thông báo trùng email
else Email hợp lệ
  Ctrl -> Ctrl : 8: bamMatKhauBCrypt(matKhau)
  Ctrl -> Table : 9: taoNguoiDung(user)
  activate Table
  Table --> Ctrl : 10: traVeNguoiDungMoi
  deactivate Table
  Ctrl --> UI : 11: thongBaoThanhCong("Đăng ký tài khoản thành công")
  UI -> User : 12: Chuyển hướng sang màn hình Đăng nhập
end
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-SEQ-001-xac-thuc-p2.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":XacThucUI" as UI
control ":AuthController" as Ctrl
entity ":USERS" as Table

User -> UI : 1: Nhập email, mật khẩu và nhấn "Đăng nhập"
activate UI
UI -> Ctrl : 2: guiYeuCauDangNhap(email, matKhau)
activate Ctrl
Ctrl -> Ctrl : 3: kiemTraSoLanDangNhapSai(email)

alt Bị tạm khóa đăng nhập (> 5 lần sai)
  Ctrl --> UI : 4: thongBaoLoi("Tài khoản bị tạm khóa 15 phút")
  UI -> User : 5: Hiển thị thông báo chờ
else Được phép kiểm tra
  Ctrl -> Table : 6: timTheoEmail(email)
  activate Table
  Table --> Ctrl : 7: traVeThongTinTaiKhoan
  deactivate Table
  Ctrl -> Ctrl : 8: doiChieuMatKhau(matKhau, hash)

  alt Mật khẩu sai hoặc tài khoản bị khóa
    Ctrl -> Ctrl : 9: ghiNhanDangNhapSai(email)
    Ctrl --> UI : 10: thongBaoLoi("Sai email hoặc mật khẩu")
    UI -> User : 11: Hiển thị cảnh báo lỗi
  else Xác thực thành công
    Ctrl -> Ctrl : 12: xoaBoDemDangNhapSai(email)
    Ctrl -> Ctrl : 13: taoTokenJWT(user)
    Ctrl --> UI : 14: traVeTokenJWT(accessToken, refreshToken)
    UI -> User : 15: Lưu phiên làm việc và chuyển tới Dashboard
  end
end
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-SEQ-001-xac-thuc-p3.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":XacThucUI" as UI
control ":AuthController" as Ctrl
entity ":USERS" as Table

User -> UI : 1: Chọn "Quên mật khẩu", nhập email đăng ký
activate UI
UI -> Ctrl : 2: guiYeuCauKhoiPhuc(email)
activate Ctrl
Ctrl -> Table : 3: timTheoEmail(email)
activate Table
Table --> Ctrl : 4: traVeKetQua
deactivate Table

alt Email không tồn tại
  Ctrl --> UI : 5: thongBaoLoi("Không tìm thấy email trên hệ thống")
  UI -> User : 6: Hiển thị thông báo kiểm tra lại email
else Email tồn tại
  Ctrl -> Ctrl : 7: taoTokenXacNhan(email)
  Ctrl -> Ctrl : 8: guiEmailXacNhan(email, token)
  Ctrl --> UI : 9: thongBaoThanhCong("Đã gửi email khôi phục mật khẩu")
  UI -> User : 10: Yêu cầu mở email kiểm tra liên kết

  User -> UI : 11: Mở liên kết, nhập mã xác nhận và mật khẩu mới
  UI -> Ctrl : 12: datLaiMatKhau(token, matKhauMoi)
  Ctrl -> Ctrl : 13: xacThucToken(token)
  Ctrl -> Ctrl : 14: bamMatKhauBCrypt(matKhauMoi)
  Ctrl -> Table : 15: capNhatMatKhau(userId, hash)
  activate Table
  Table --> Ctrl : 16: traVeKetQuaCapNhat
  deactivate Table
  Ctrl --> UI : 17: thongBaoThanhCong("Đặt lại mật khẩu thành công")
  UI -> User : 18: Chuyển hướng sang màn hình Đăng nhập
end
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-CLS-001-xac-thuc.puml"] = SKIN_CLS + """
class "XacThucUI" <<boundary>> {
  + hienThiFormDangKy()
  + hienThiFormDangNhap()
  + hienThiFormQuenMatKhau()
  + thongBaoLoi(msg)
  + thongBaoThanhCong(msg)
}

class "AuthController" <<control>> {
  + guiYeuCauDangKy(name, email, pass)
  + guiYeuCauDangNhap(email, pass)
  + guiYeuCauKhoiPhuc(email)
  + datLaiMatKhau(token, newPass)
  + kiemTraSoLanDangNhapSai(email)
  + taoTokenJWT(user)
}

class "USERS" <<entity>> {
  - id : bigint
  - email : varchar(255)
  - password_hash : varchar(72)
  - name : varchar(120)
  - role : varchar(16)
  - is_active : boolean
  - token_version : int
  --
  + timTheoEmail(email)
  + taoNguoiDung(user)
  + capNhatMatKhau(id, hash)
}

XacThucUI "1" --> "1" AuthController : goiXuLy
AuthController "1" --> "*" USERS : truyVan
@enduml
"""

# ==============================================================================
# 3.2.2. CHỨC NĂNG "TẠO CHUYẾN ĐI"
# ==============================================================================
diagrams["DGM-ACT-002-tao-chuyen-di.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở hộp thoại "Tạo chuyến đi mới";
if (Nhập câu mô tả tự do để AI gợi ý?) then (Có)
  :Nhập mô tả chuyến đi (VD: Đi Đà Nẵng 3 ngày 2 đêm);
  :Nhấn "Trích xuất thông tin bằng AI";
  |Hệ thống|
  :Phân tích câu văn bản qua mô hình LLM;
  :Tự động điền điểm đến, ngày đi, số người, phong cách;
  |Người dùng|
  :Xem thông tin được điền sẵn;
else (Không)
  |Người dùng|
  :Tự chọn điểm đến trong danh mục có sẵn;
  :Chọn ngày bắt đầu, ngày kết thúc và ngân sách;
endif

:Nhấn nút "Xác nhận tạo chuyến đi";

|Hệ thống|
:Kiểm tra tính hợp lệ dữ liệu (ngày về >= ngày đi, ngân sách > 0);
if (Dữ liệu hợp lệ?) then (Có)
  :Lưu bản ghi chuyến đi vào bảng TRIPS;
  :Tự động khởi tạo danh sách ngày rỗng vào ITINERARY_DAYS;
  :Thông báo tạo chuyến đi thành công;
  |Người dùng|
  :Điều hướng sang màn hình Chi tiết chuyến đi;
  stop
else (Không)
  :Thông báo lỗi dữ liệu không hợp lệ;
  |Người dùng|
  :Hiển thị cảnh báo yêu cầu nhập lại;
  stop
endif
@enduml
"""

diagrams["DGM-SEQ-002-tao-chuyen-di-p1.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":TripUI" as UI
control ":TripController" as Ctrl
entity ":DESTINATIONS" as Dest

User -> UI : 1: Mở form "Tạo chuyến đi mới"
activate UI
UI -> Ctrl : 2: layDanhSachDiemDen()
activate Ctrl
Ctrl -> Dest : 3: layDanhSachDiemDen()
activate Dest
Dest --> Ctrl : 4: traVeDanhSachDiemDen
deactivate Dest
Ctrl --> UI : 5: traVeDuLieuDiemDen
deactivate Ctrl
UI -> User : 6: Hiển thị danh mục điểm đến chuẩn hóa (Hà Nội, Đà Nẵng, Phú Quốc...)
deactivate UI
@enduml
"""

diagrams["DGM-SEQ-002-tao-chuyen-di-p2.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":TripUI" as UI
control ":TripController" as Ctrl

User -> UI : 1: Nhập câu mô tả và nhấn "Trích xuất thông tin"
activate UI
UI -> Ctrl : 2: guiMoTaChuyenDi(moTaVanBan)
activate Ctrl
Ctrl -> Ctrl : 3: goiAiTrichXuatThongTin(moTaVanBan)
Ctrl -> Ctrl : 4: phanTichKetQuaJson(diemDen, soNgay, soNguoi, phongCach)
Ctrl --> UI : 5: traVeThongTinTrichXuat
deactivate Ctrl
UI -> User : 6: Điền tự động các trường vào form tạo chuyến đi
deactivate UI
@enduml
"""

diagrams["DGM-SEQ-002-tao-chuyen-di-p3.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":TripUI" as UI
control ":TripController" as Ctrl
entity ":TRIPS" as Trips
entity ":ITINERARY_DAYS" as Days

User -> UI : 1: Kiểm tra thông tin và nhấn "Xác nhận tạo chuyến đi"
activate UI
UI -> Ctrl : 2: taoChuyenDiMoi(dto)
activate Ctrl
Ctrl -> Ctrl : 3: kiemTraHopLe(ngayDi, ngayVe, nganSach)

alt Dữ liệu không hợp lệ
  Ctrl --> UI : 4: thongBaoLoi("Ngày về phải sau ngày bắt đầu")
  UI -> User : 5: Hiển thị thông báo lỗi
else Dữ liệu hợp lệ
  Ctrl -> Trips : 6: luuChuyenDi(trip)
  activate Trips
  Trips --> Ctrl : 7: traVeChuyenDiMoi(trip_id)
  deactivate Trips

  loop Từng ngày trong khoảng thời gian chuyến đi
    Ctrl -> Days : 8: taoNgayLichTrinh(trip_id, day_number, date)
    activate Days
    Days --> Ctrl : 9: traVeNgayMoi
    deactivate Days
  end

  Ctrl --> UI : 10: thongBaoThanhCong("Tạo chuyến đi thành công", trip_id)
  UI -> User : 11: Điều hướng vào màn hình Chi tiết chuyến đi
end
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-CLS-002-tao-chuyen-di.puml"] = SKIN_CLS + """
class "TripUI" <<boundary>> {
  + hienThiFormTaoChuyenDi()
  + nhapThongTinChuyenDi()
  + dienThongTinTuAI(dto)
  + dieuHuongChiTiet(tripId)
}

class "TripController" <<control>> {
  + layDanhSachDiemDen()
  + guiMoTaChuyenDi(prompt)
  + taoChuyenDiMoi(dto)
  + kiemTraHopLe(dto)
}

class "TRIPS" <<entity>> {
  - id : bigint
  - user_id : bigint
  - destination_id : bigint
  - title : varchar(160)
  - start_date : date
  - end_date : date
  - budget : bigint
  --
  + luuChuyenDi(trip)
  + timTheoId(id)
}

class "ITINERARY_DAYS" <<entity>> {
  - id : bigint
  - trip_id : bigint
  - day_number : smallint
  - date : date
  --
  + taoNgayLichTrinh(day)
}

TripUI "1" --> "1" TripController : goiXuLy
TripController "1" --> "*" TRIPS : docGhi
TripController "1" --> "*" ITINERARY_DAYS : taoLichTrinh
@enduml
"""

# ==============================================================================
# 3.2.3. CHỨC NĂNG "THÊM HOẠT ĐỘNG VÀO LỊCH TRÌNH"
# ==============================================================================
diagrams["DGM-ACT-003-them-hoat-dong.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở màn hình Chi tiết lịch trình;
:Chọn ngày lịch trình cần bổ sung hoạt động;
:Nhấn nút "Thêm hoạt động";
if (Tìm kiếm từ kho địa điểm du lịch?) then (Có)
  :Nhập từ khóa tìm địa danh, nhà hàng;
  |Hệ thống|
  :Truy vấn danh sách địa điểm phù hợp;
  |Người dùng|
  :Chọn một địa điểm từ kết quả gợi ý;
else (Không)
  |Người dùng|
  :Tự nhập tên hoạt động tùy chọn;
endif

:Thiết lập khung giờ và chi phí ước tính;
:Nhấn "Lưu hoạt động";

|Hệ thống|
:Kiểm tra tính hợp lệ về thời gian;
if (Khung giờ hợp lệ?) then (Có)
  :Gán số thứ tự hoạt động trong ngày (order_index);
  :Lưu hoạt động mới vào bảng ACTIVITIES;
  :Cập nhật tổng chi phí dự tính của chuyến đi;
  :Thông báo thêm hoạt động thành công;
  |Người dùng|
  :Hoạt động mới hiển thị trên Dòng thời gian (Timeline);
  stop
else (Không)
  :Báo lỗi thời gian không hợp lệ hoặc trùng lặp;
  |Người dùng|
  :Hiển thị lỗi và yêu cầu chỉnh sửa;
  stop
endif
@enduml
"""

diagrams["DGM-SEQ-003-them-hoat-dong-p1.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":LichTrinhUI" as UI
control ":ItineraryController" as Ctrl
entity ":PLACES" as Places

User -> UI : 1: Chọn ngày và nhập từ khóa tìm kiếm địa điểm
activate UI
UI -> Ctrl : 2: timKiemDiaDiem(tuKhoa, category)
activate Ctrl
Ctrl -> Places : 3: timKiemDiaDiem(tuKhoa)
activate Places
Places --> Ctrl : 4: traVeDanhSachDiaDiem
deactivate Places
Ctrl --> UI : 5: traVeKetQuaDiaDiem
deactivate Ctrl
UI -> User : 6: Hiển thị danh sách gợi ý kèm ảnh, rating và giá vé
deactivate UI
@enduml
"""

diagrams["DGM-SEQ-003-them-hoat-dong-p2.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":LichTrinhUI" as UI
control ":ItineraryController" as Ctrl

User -> UI : 1: Chọn địa điểm, nhập giờ bắt đầu, giờ kết thúc, chi phí
activate UI
UI -> Ctrl : 2: kiemTraKhungGio(dayId, gioBatDau, gioKetThuc)
activate Ctrl
Ctrl -> Ctrl : 3: doiChieuXungDotThoiGian(dayId, start, end)

alt Bị xung đột khung giờ với hoạt động khác
  Ctrl --> UI : 4: canhBaoXungDot("Trùng khung giờ với hoạt động trước")
  UI -> User : 5: Hiển thị cảnh báo thời gian
else Khung giờ hợp lệ
  Ctrl --> UI : 6: xacNhanThoiGianHopLe()
  UI -> User : 7: Cho phép lưu hoạt động
end
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-SEQ-003-them-hoat-dong-p3.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":LichTrinhUI" as UI
control ":ItineraryController" as Ctrl
entity ":ACTIVITIES" as Acts

User -> UI : 1: Nhấn nút "Lưu hoạt động vào lịch trình"
activate UI
UI -> Ctrl : 2: luuHoatDong(dayId, ActivityDto)
activate Ctrl
Ctrl -> Acts : 3: layThuTuLonNhat(dayId)
activate Acts
Acts --> Ctrl : 4: traVeThuTuHienTai(maxIndex)
deactivate Acts
Ctrl -> Ctrl : 5: ganThuTuMoi(maxIndex + 1)

Ctrl -> Acts : 6: luuHoatDong(activity)
activate Acts
Acts --> Ctrl : 7: traVeHoatDongMoi
deactivate Acts

Ctrl -> Ctrl : 8: capNhatTongNganSachDuKien(tripId)
Ctrl --> UI : 9: thongBaoThanhCong("Thêm hoạt động thành công")
deactivate Ctrl
UI -> User : 10: Hiển thị thẻ hoạt động trên Timeline lịch trình
deactivate UI
@enduml
"""

diagrams["DGM-CLS-003-them-hoat-dong.puml"] = SKIN_CLS + """
class "LichTrinhUI" <<boundary>> {
  + hienThiLichTrinh(dayId)
  + moModalThemHoatDong()
  + chonDiaDiem(placeId)
  + capNhatTimeline()
}

class "ItineraryController" <<control>> {
  + timKiemDiaDiem(keyword)
  + kiemTraKhungGio(dayId, start, end)
  + luuHoatDong(dayId, dto)
  + capNhatThuTu(dayId, listOrder)
}

class "PLACES" <<entity>> {
  - id : bigint
  - name : varchar(255)
  - category : varchar(64)
  - rating : numeric
  --
  + timKiemDiaDiem(tuKhoa)
}

class "ACTIVITIES" <<entity>> {
  - id : bigint
  - itinerary_day_id : bigint
  - title : varchar(200)
  - start_time : time
  - end_time : time
  - estimated_cost : bigint
  - order_index : smallint
  --
  + layThuTuLonNhat(dayId)
  + luuHoatDong(act)
}

LichTrinhUI "1" --> "1" ItineraryController : goiXuLy
ItineraryController "1" --> "*" PLACES : timKiem
ItineraryController "1" --> "*" ACTIVITIES : quanLyHoatDong
@enduml
"""

# ==============================================================================
# 3.2.4. CHỨC NĂNG "SINH LỊCH TRÌNH TỰ ĐỘNG BẰNG AI"
# ==============================================================================
diagrams["DGM-ACT-004-sinh-lich-trinh.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở tính năng "Sinh lịch trình thông minh bằng AI";
:Chọn phong cách (trải nghiệm, nghỉ dưỡng, ẩm thực);
:Chọn mức chi tiêu (tiết kiệm, tiêu chuẩn, cao cấp);
:Nhấn nút "Yêu cầu AI lập lịch";

|Hệ thống|
:Thu thập thông tin chuyến đi và dữ liệu thời tiết;
:Trích xuất các địa điểm nổi tiếng tại điểm đến;
:Xây dựng cấu trúc prompt nghiệp vụ chi tiết;
:Gửi yêu cầu tới mô hình ngôn ngữ lớn (OpenAI);
:Nhận và kiểm tra tính hợp lệ cú pháp JSON;
:Tự động phân bổ hoạt động vào từng ngày lịch trình;
:Tạo các phương án dự phòng (activity alternatives);
:Lưu đề xuất lịch trình vào CSDL;
:Thông báo lịch trình đã được khởi tạo;
|Người dùng|
:Xem toàn bộ lịch trình đa ngày do AI gợi ý;
stop
@enduml
"""

diagrams["DGM-SEQ-004-sinh-lich-trinh-p1.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":AiPlannerUI" as UI
control ":AiTripPlannerController" as Ctrl
entity ":TRIPS" as Trips

User -> UI : 1: Chọn sở thích và nhấn "Yêu cầu AI lập lịch"
activate UI
UI -> Ctrl : 2: sinhLichTrinhAI(tripId, soThichDto)
activate Ctrl
Ctrl -> Trips : 3: layThongTinChuyenDi(tripId)
activate Trips
Trips --> Ctrl : 4: traVeThongTinChuyenDi(diemDen, soNgay, nganSach)
deactivate Trips
Ctrl -> Ctrl : 5: layDuBaoThoiTiet(diemDen, ngayDi, ngayVe)
Ctrl -> Ctrl : 6: tongHopTriThucDiemDen(diemDen)
Ctrl --> UI : 7: thongBaoDangXuLy("AI đang phân tích và thiết kế lịch trình...")
deactivate Ctrl
UI -> User : 8: Hiển thị thanh tiến trình chờ xử lý
deactivate UI
@enduml
"""

diagrams["DGM-SEQ-004-sinh-lich-trinh-p2.puml"] = SKIN_SEQ + """
control ":AiTripPlannerController" as Ctrl
control ":OpenAiLlmGateway" as LLM

Ctrl -> Ctrl : 1: xayDungPromptCauTruc(chuyenDi, thoiTiet, triThuc)
activate Ctrl
Ctrl -> LLM : 2: goiChatCompletion(structuredPrompt)
activate LLM
LLM --> Ctrl : 3: traVeKetQuaJsonLichTrinh
deactivate LLM
Ctrl -> Ctrl : 4: kiemTraCuPhapVaToaDo(jsonResponse)
Ctrl -> Ctrl : 5: toiUuCungDuongDiChuyen(danhSachHoatDong)
Ctrl --> Ctrl : 6: xacNhanLichTrinhToiUu()
deactivate Ctrl
@enduml
"""

diagrams["DGM-SEQ-004-sinh-lich-trinh-p3.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":AiPlannerUI" as UI
control ":AiTripPlannerController" as Ctrl
entity ":ACTIVITIES" as Acts

Ctrl -> Acts : 1: luuHangLoatHoatDong(danhSachHoatDong)
activate Ctrl
activate Acts
Acts --> Ctrl : 2: traVeKetQuaLuu
deactivate Acts
Ctrl --> UI : 3: thongBaoThanhCong("Lịch trình AI đã sẵn sàng", generatedPlan)
deactivate Ctrl
activate UI
UI -> User : 4: Hiển thị toàn bộ lịch trình gợi ý với chi tiết từng ngày
deactivate UI
@enduml
"""

diagrams["DGM-CLS-004-sinh-lich-trinh.puml"] = SKIN_CLS + """
class "AiPlannerUI" <<boundary>> {
  + hienThiFormTuyChonAI()
  + guiYeuCauSinhLichTrinh()
  + hienThiTienTrinhXuLy()
  + xemLichTrinhGoiY()
}

class "AiTripPlannerController" <<control>> {
  + sinhLichTrinhAI(tripId, dto)
  + xayDungPromptCauTruc(trip, weather)
  + kiemTraCuPhapVaToaDo(json)
  + luuLichTrinhVaoCSDL(tripId, plan)
}

class "TRIPS" <<entity>> {
  - id : bigint
  - destination_id : bigint
  - start_date : date
  - end_date : date
  - budget : bigint
  --
  + layThongTinChuyenDi(id)
}

class "ACTIVITIES" <<entity>> {
  - id : bigint
  - itinerary_day_id : bigint
  - title : varchar(200)
  - order_index : smallint
  --
  + luuHangLoatHoatDong(list)
}

AiPlannerUI "1" --> "1" AiTripPlannerController : goiXuLy
AiTripPlannerController "1" --> "*" TRIPS : docDuLieu
AiTripPlannerController "1" --> "*" ACTIVITIES : taoHoatDong
@enduml
"""

# ==============================================================================
# 3.2.5. CHỨC NĂNG "TRÒ CHUYỆN VỚI TRỢ LÝ AI VÀ ÁP DỤNG ĐỀ XUẤT"
# ==============================================================================
diagrams["DGM-ACT-005-tro-ly-ai.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở cửa sổ trò chuyện với Trợ lý AI;
:Nhập tin nhắn yêu cầu (VD: "Đổi điểm ăn tối ngày 1 sang món chay");
:Nhấn nút "Gửi";

|Hệ thống|
:Lưu tin nhắn người dùng vào CSDL;
:Thu thập ngữ cảnh chuyến đi và lịch sử trò chuyện;
:Kết nối tới mô hình AI qua luồng SSE Streaming;
:Truyền phát từng từ câu trả lời về màn hình;
if (Câu trả lời có kèm gói đề xuất sửa lịch trình?) then (Có)
  :Tạo bản ghi đề xuất (AI Proposal) ở trạng thái PENDING;
  :Hiển thị nút "Xem & Áp dụng đề xuất";
  |Người dùng|
  :Xem chi tiết các thay đổi hoạt động được đề xuất;
  :Nhấn nút "Áp dụng vào lịch trình";
  |Hệ thống|
  :Cập nhật các hoạt động mới vào bảng ACTIVITIES;
  :Đổi trạng thái đề xuất thành APPLIED;
  |Người dùng|
  :Lịch trình được cập nhật tức thì;
  stop
else (Không)
  |Người dùng|
  :Xem thông tin tư vấn và tiếp tục trò chuyện;
  stop
endif
@enduml
"""

diagrams["DGM-SEQ-005-tro-ly-ai-p1.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":ChatAiUI" as UI
control ":AiChatAssistantController" as Ctrl
control ":OpenAiLlmGateway" as LLM
entity ":MESSAGES" as Msgs

User -> UI : 1: Nhập tin nhắn hỏi đáp và nhấn Gửi
activate UI
UI -> Ctrl : 2: guiTinNhanAI(convId, noiDung) [SSE]
activate Ctrl
Ctrl -> Msgs : 3: luuTinNhan(convId, "USER", noiDung)
activate Msgs
Msgs --> Ctrl : 4: traVeTinNhanDaLuu
deactivate Msgs

Ctrl -> LLM : 5: streamChat(messagesWithContext)
activate LLM
loop Nhận luồng token phản hồi
  LLM --> Ctrl : 6: textChunk
  Ctrl --> UI : 7: data: {"chunk": "..."}
  UI -> User : 8: Hiển thị văn bản trả lời từng từ mượt mà
end
deactivate LLM
Ctrl -> Msgs : 9: luuTinNhan(convId, "ASSISTANT", fullReply)
activate Msgs
Msgs --> Ctrl : 10: traVeTinNhanDaLuu
deactivate Msgs
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-SEQ-005-tro-ly-ai-p2.puml"] = SKIN_SEQ + """
control ":AiChatAssistantController" as Ctrl
entity ":AI_PROPOSALS" as Prop
boundary ":ChatAiUI" as UI
actor ":NguoiDung" as User

Ctrl -> Ctrl : 1: kiemTraDeXuatThayDoi(replyContent)
activate Ctrl

opt Phản hồi có chứa đề xuất sửa lịch trình
  Ctrl -> Prop : 2: luuDeXuat(tripId, changesJson, "PENDING")
  activate Prop
  Prop --> Ctrl : 3: traVeDeXuatMoi(proposalId)
  deactivate Prop
  Ctrl --> UI : 4: data: {"proposalId": proposalId, "summary": "..."}
  UI -> User : 5: Hiển thị thẻ đề xuất kèm nút "Xem & Áp dụng"
end
deactivate Ctrl
@enduml
"""

diagrams["DGM-SEQ-005-tro-ly-ai-p3.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":ChatAiUI" as UI
control ":AiChatAssistantController" as Ctrl
entity ":AI_PROPOSALS" as Prop
entity ":ACTIVITIES" as Acts

User -> UI : 1: Nhấn nút "Áp dụng đề xuất vào lịch trình"
activate UI
UI -> Ctrl : 2: apDungDeXuat(proposalId)
activate Ctrl
Ctrl -> Prop : 3: layChiTietDeXuat(proposalId)
activate Prop
Prop --> Ctrl : 4: traVeThongTinDeXuat(changesJson)
deactivate Prop

Ctrl -> Acts : 5: capNhatHoatDong(changesJson)
activate Acts
Acts --> Ctrl : 6: traVeKetQuaCapNhat
deactivate Acts

Ctrl -> Prop : 7: capNhatTrangThaiDeXuat(proposalId, "APPLIED")
activate Prop
Prop --> Ctrl : 8: traVeKetQua
deactivate Prop

Ctrl --> UI : 9: thongBaoThanhCong("Đã áp dụng thay đổi vào lịch trình")
deactivate Ctrl
UI -> User : 10: Lịch trình chuyến đi được đồng bộ tự động
deactivate UI
@enduml
"""

diagrams["DGM-CLS-005-tro-ly-ai.puml"] = SKIN_CLS + """
class "ChatAiUI" <<boundary>> {
  + hienThiKhungChat()
  + guiTinNhan()
  + nhanTokenSSE(chunk)
  + hienThiTheDeXuat(propId)
}

class "AiChatAssistantController" <<control>> {
  + guiTinNhanAI(convId, content)
  + streamChat(convId, message)
  + apDungDeXuat(proposalId)
}

class "MESSAGES" <<entity>> {
  - id : bigint
  - conversation_id : bigint
  - role : varchar(16)
  - content : text
  --
  + luuTinNhan(convId, role, text)
}

class "AI_PROPOSALS" <<entity>> {
  - id : bigint
  - trip_id : bigint
  - status : varchar(16)
  - changes_json : jsonb
  --
  + luuDeXuat(tripId, json, status)
  + capNhatTrangThaiDeXuat(id, status)
}

ChatAiUI "1" --> "1" AiChatAssistantController : ketNoiSSE
AiChatAssistantController "1" --> "*" MESSAGES : luuTinNhan
AiChatAssistantController "1" --> "*" AI_PROPOSALS : quanLyDeXuat
@enduml
"""

# ==============================================================================
# 3.2.6. CHỨC NĂNG "CHIA SẺ BÀI VIẾT CỘNG ĐỒNG"
# ==============================================================================
diagrams["DGM-ACT-006-cong-dong.puml"] = SKIN_ACT + """
|Người dùng|
start
:Mở mục "Cộng đồng du lịch";
:Xem các bài viết kinh nghiệm và cẩm nang;
if (Đăng bài viết mới?) then (Có)
  :Nhấn nút "Tạo bài viết";
  :Nhập tiêu đề, nội dung kinh nghiệm;
  :Gắn liên kết với chuyến đi thực tế (tùy chọn);
  :Nhấn "Đăng bài";
  |Hệ thống|
  :Kiểm tra nội dung hợp lệ;
  :Lưu bài viết vào bảng BLOG_POSTS;
  :Thông báo đăng bài thành công;
  |Người dùng|
  :Bài viết xuất hiện trên Bảng tin;
else (Không)
endif

|Người dùng|
:Mở bài viết của thành viên khác;
:Gửi bình luận hoặc nhấn nút "Thích bài viết";

|Hệ thống|
:Lưu bình luận mới hoặc tăng bộ đếm lượt thích;
:Cập nhật số lượt tương tác bài viết;
|Người dùng|
:Xem bình luận và số lượt thích được cập nhật;
stop
@enduml
"""

diagrams["DGM-SEQ-006-cong-dong-p1.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":CongDongUI" as UI
control ":CommunityPostController" as Ctrl
entity ":BLOG_POSTS" as Posts

User -> UI : 1: Soạn tiêu đề, nội dung kinh nghiệm và nhấn "Đăng bài"
activate UI
UI -> Ctrl : 2: taoBaiViet(dto)
activate Ctrl
Ctrl -> Ctrl : 3: kiemTraNoiDungHopLe(tieuDe, noiDung)

alt Dữ liệu không hợp lệ
  Ctrl --> UI : 4: thongBaoLoi("Tiêu đề và nội dung không được để trống")
  UI -> User : 5: Hiển thị lỗi yêu cầu hoàn thiện
else Hợp lệ
  Ctrl -> Posts : 6: luuBaiViet(post)
  activate Posts
  Posts --> Ctrl : 7: traVeBaiVietMoi(postId)
  deactivate Posts
  Ctrl --> UI : 8: thongBaoThanhCong("Đăng bài viết thành công", post)
  UI -> User : 9: Hiển thị bài viết mới trên đầu Bảng tin
end
deactivate Ctrl
deactivate UI
@enduml
"""

diagrams["DGM-SEQ-006-cong-dong-p2.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":CongDongUI" as UI
control ":CommunityPostController" as Ctrl
entity ":BLOG_COMMENTS" as Cmts

User -> UI : 1: Nhập nội dung bình luận vào bài viết
activate UI
UI -> Ctrl : 2: guiBinhLuan(postId, noiDung)
activate Ctrl
Ctrl -> Cmts : 3: luuBinhLuan(postId, userId, noiDung)
activate Cmts
Cmts --> Ctrl : 4: traVeBinhLuanMoi
deactivate Cmts
Ctrl --> UI : 5: thongBaoThanhCong("Bình luận đã được gửi")
deactivate Ctrl
UI -> User : 6: Hiển thị bình luận mới ngay dưới bài viết
deactivate UI
@enduml
"""

diagrams["DGM-SEQ-006-cong-dong-p3.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":CongDongUI" as UI
control ":CommunityPostController" as Ctrl
entity ":BLOG_POSTS" as Posts

User -> UI : 1: Nhấn biểu tượng Trái tim để thích bài viết
activate UI
UI -> Ctrl : 2: upvoteBaiViet(postId)
activate Ctrl
Ctrl -> Posts : 3: tangLuotThich(postId)
activate Posts
Posts --> Ctrl : 4: traVeSoLuotThichMoi
deactivate Posts
Ctrl --> UI : 5: capNhatTrangThaiThich(soLuotThich)
deactivate Ctrl
UI -> User : 6: Đổi màu icon trái tim và tăng số lượt thích
deactivate UI
@enduml
"""

diagrams["DGM-CLS-006-cong-dong.puml"] = SKIN_CLS + """
class "CongDongUI" <<boundary>> {
  + hienThiBangTin()
  + moFormDangBai()
  + guiBinhLuan(postId, content)
  + nhanNutThich(postId)
}

class "CommunityPostController" <<control>> {
  + taoBaiViet(dto)
  + guiBinhLuan(postId, content)
  + upvoteBaiViet(postId)
}

class "BLOG_POSTS" <<entity>> {
  - id : bigint
  - user_id : bigint
  - title : varchar(200)
  - content : text
  - upvote_count : int
  --
  + luuBaiViet(post)
  + tangLuotThich(postId)
}

class "BLOG_COMMENTS" <<entity>> {
  - id : bigint
  - post_id : bigint
  - user_id : bigint
  - content : text
  --
  + luuBinhLuan(cmt)
}

CongDongUI "1" --> "1" CommunityPostController : goiXuLy
CommunityPostController "1" --> "*" BLOG_POSTS : quanLyBaiViet
CommunityPostController "1" --> "*" BLOG_COMMENTS : quanLyBinhLuan
@enduml
"""

# ==============================================================================
# 3.2.7. CHỨC NĂNG "QUẢN TRỊ TRI THỨC ĐIỂM ĐẾN"
# ==============================================================================
diagrams["DGM-ACT-007-tri-thuc.puml"] = SKIN_ACT + """
|Quản trị viên|
start
:Đăng nhập vào Cổng quản trị (Admin Portal);
:Xem thống kê tổng quan (người dùng, chuyến đi, bài viết);
if (Chọn quản lý người dùng hay tri thức?) then (Quản lý người dùng)
  :Tìm kiếm tài khoản người dùng theo email;
  :Chọn Khóa hoặc Mở khóa tài khoản;
  |Hệ thống|
  :Cập nhật trạng thái is_active và tăng token_version;
  :Thu hồi hiệu lực toàn bộ phiên làm việc của tài khoản;
  :Thông báo cập nhật tài khoản thành công;
else (Quản lý tri thức điểm đến)
  |Quản trị viên|
  :Xem danh sách tri thức cẩm nang điểm đến;
  :Biên tập nội dung hoặc chọn "Phê duyệt tri thức";
  |Hệ thống|
  :Cập nhật trạng thái tri thức thành APPROVED;
  :Đồng bộ dữ liệu phục vụ trợ lý ảo AI tra cứu;
  :Thông báo phê duyệt thành công;
endif
|Quản trị viên|
:Xem bảng dữ liệu quản trị đã cập nhật;
stop
@enduml
"""

diagrams["DGM-SEQ-007-tri-thuc-p1.puml"] = SKIN_SEQ + """
actor ":QuanTriVien" as Admin
boundary ":AdminUI" as UI
control ":AdminController" as Ctrl
entity ":USERS" as Users

Admin -> UI : 1: Tìm tài khoản và nhấn "Khóa tài khoản"
activate UI
UI -> Ctrl : 2: khoaTaiKhoan(userId)
activate Ctrl
Ctrl -> Users : 3: capNhatTrangThai(userId, is_active=False)
activate Users
Users --> Ctrl : 4: traVeKetQuaCapNhat
deactivate Users
Ctrl -> Ctrl : 5: thuHoiPhienDangNhap(userId)
Ctrl --> UI : 6: thongBaoThanhCong("Đã khóa tài khoản thành công")
deactivate Ctrl
UI -> Admin : 7: Cập nhật nhãn trạng thái người dùng thành "Đã khóa"
deactivate UI
@enduml
"""

diagrams["DGM-SEQ-007-tri-thuc-p2.puml"] = SKIN_SEQ + """
actor ":QuanTriVien" as Admin
boundary ":AdminUI" as UI
control ":AdminController" as Ctrl
entity ":DESTINATION_KNOWLEDGE" as Know

Admin -> UI : 1: Nhập nội dung cẩm nang mới và nhấn "Lưu tri thức"
activate UI
UI -> Ctrl : 2: luuTriThuc(dto)
activate Ctrl
Ctrl -> Know : 3: luuTriThuc(knowledge)
activate Know
Know --> Ctrl : 4: traVeTriThucMoi(id)
deactivate Know
Ctrl --> UI : 5: thongBaoThanhCong("Đã lưu mục tri thức điểm đến")
deactivate Ctrl
UI -> Admin : 6: Thêm mục tri thức mới vào danh sách quản lý
deactivate UI
@enduml
"""

diagrams["DGM-SEQ-007-tri-thuc-p3.puml"] = SKIN_SEQ + """
actor ":QuanTriVien" as Admin
boundary ":AdminUI" as UI
control ":AdminController" as Ctrl
entity ":DESTINATION_KNOWLEDGE" as Know

Admin -> UI : 1: Chọn mục tri thức chờ duyệt và nhấn "Phê duyệt"
activate UI
UI -> Ctrl : 2: pheDuyetTriThuc(knowledgeId)
activate Ctrl
Ctrl -> Know : 3: capNhatTrangThaiTriThuc(knowledgeId, "APPROVED")
activate Know
Know --> Ctrl : 4: traVeKetQuaCapNhat
deactivate Know
Ctrl -> Ctrl : 5: capNhatVectorDuLieuChoAI(knowledgeId)
Ctrl --> UI : 6: thongBaoThanhCong("Đã duyệt tri thức công khai")
deactivate Ctrl
UI -> Admin : 7: Cập nhật trạng thái thành "Đã phê duyệt"
deactivate UI
@enduml
"""

diagrams["DGM-CLS-007-tri-thuc.puml"] = SKIN_CLS + """
class "AdminUI" <<boundary>> {
  + hienThiDashboardQuanTri()
  + hienThiDanhSachNguoiDung()
  + khoaTaiKhoan(userId)
  + pheDuyetTriThuc(id)
}

class "AdminController" <<control>> {
  + khoaTaiKhoan(userId)
  + luuTriThuc(dto)
  + pheDuyetTriThuc(id)
}

class "USERS" <<entity>> {
  - id : bigint
  - email : varchar(255)
  - is_active : boolean
  - token_version : int
  --
  + capNhatTrangThai(id, status)
}

class "DESTINATION_KNOWLEDGE" <<entity>> {
  - id : bigint
  - destination_id : bigint
  - title : varchar(200)
  - content : text
  - status : varchar(16)
  --
  + luuTriThuc(know)
  + capNhatTrangThaiTriThuc(id, status)
}

AdminUI "1" --> "1" AdminController : goiXuLy
AdminController "1" --> "*" USERS : quanLyNguoiDung
AdminController "1" --> "*" DESTINATION_KNOWLEDGE : quanLyTriThuc
@enduml
"""

# ==============================================================================
# GHI VÀ RENDER TẤT CẢ FILE
# ==============================================================================
def write_and_render_all():
    print(f"Total diagrams to write: {len(diagrams)}")
    for filename, content in diagrams.items():
        puml_path = PUML_DIR / filename
        with open(puml_path, "w", encoding="utf-8") as f:
            f.write(content.strip())
        print(f"Wrote {filename}")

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
