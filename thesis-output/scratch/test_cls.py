import sys
import os
sys.path.insert(0, 'thesis-output/scripts')
from render_plantuml import render_puml

test_cls = """@startuml test_cls
skinparam shadowing false
skinparam defaultFontName Arial
skinparam defaultFontSize 11
skinparam dpi 200

skinparam class {
    BackgroundColor #FFFFFF
    BorderColor #0288D1
    ArrowColor #0288D1
    HeaderBackgroundColor #E1F5FE
}

class "DangKyUI" <<boundary>> {
  + hienThiFormDangKy()
  + nhapThongTin(hoTen, email, matKhau)
  + thongBaoLoi(msg)
  + thongBaoThanhCong()
}

class "DangKyController" <<control>> {
  + guiThongTinDangKy(dto)
  + kiemTraHopLe(dto)
  + bamMatKhauBCrypt(pass)
}

class "IHeCSDL" <<entity>> {
  + kiemTraEmail(email)
  + taoBanGhi(user)
}

class "USERS" <<entity>> {
  - id : bigint
  - email : varchar
  - password_hash : varchar
  - name : varchar
  - role : varchar
  --
  + timTheoEmail(email)
  + chenNguoiDung(user)
}

DangKyUI "1" --> "1" DangKyController : goiXuLy
DangKyController "1" --> "1" IHeCSDL : docGhi
IHeCSDL "1" --> "*" USERS : truyVan
@enduml"""

with open('thesis-output/diagrams/test/test_cls.puml', 'w', encoding='utf-8') as f:
    f.write(test_cls)

render_puml('thesis-output/diagrams/test/test_cls.puml', 'thesis-output/diagrams/test/test_cls.png')
