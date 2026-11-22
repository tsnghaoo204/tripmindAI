import sys
import os
sys.path.insert(0, 'thesis-output/scripts')
from render_plantuml import render_puml

test_seq = """@startuml test_seq
skinparam shadowing false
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

actor "Người dùng" as User
boundary "DangKyUI" as UI
control "DangKyController" as Ctrl
entity "iHeCSDL : IHeCSDL" as DB
entity "USERS : USERS" as Table

User -> UI : 1: Nhập họ tên, email, mật khẩu
activate UI
UI -> Ctrl : 2: guiThongTinDangKy()
activate Ctrl
Ctrl -> Ctrl : 3: kiemTraHopLe()
Ctrl -> DB : 4: kiemTraEmail()
activate DB
DB -> Table : 5: timTheoEmail()
activate Table
Table --> DB : 6: kết quả
deactivate Table
DB --> Ctrl : 7: kết quả
deactivate DB

alt Email đã tồn tại
  Ctrl --> UI : 8: thongBaoLoi("Email đã tồn tại")
  UI -> User : 9: Hiển thị thông báo lỗi
else Email hợp lệ
  Ctrl -> Ctrl : 10: bamMatKhauBCrypt()
  Ctrl -> DB : 11: taoBanGhi()
  activate DB
  DB -> Table : 12: chenNguoiDung()
  activate Table
  Table --> DB : 13: thanhCong
  deactivate Table
  DB --> Ctrl : 14: thanhCong
  deactivate DB
  Ctrl --> UI : 15: thongBaoThanhCong()
  UI -> User : 16: Chuyển hướng sang trang Đăng nhập
end
deactivate Ctrl
deactivate UI
@enduml"""

with open('thesis-output/diagrams/test/test_seq.puml', 'w', encoding='utf-8') as f:
    f.write(test_seq)

render_puml('thesis-output/diagrams/test/test_seq.puml', 'thesis-output/diagrams/test/test_seq.png')
