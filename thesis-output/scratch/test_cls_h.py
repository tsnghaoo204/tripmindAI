import sys
import os
sys.path.insert(0, 'thesis-output/scripts')
from render_plantuml import render_puml

test_cls = """@startuml test_cls_h
left to right direction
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
@enduml"""

with open('thesis-output/diagrams/test/test_cls_h.puml', 'w', encoding='utf-8') as f:
    f.write(test_cls)

render_puml('thesis-output/diagrams/test/test_cls_h.puml', 'thesis-output/diagrams/test/test_cls_h.png')
