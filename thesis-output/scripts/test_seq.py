import sys
from pathlib import Path
from PIL import Image

sys.path.insert(0, str(Path(__file__).parent))
from render_plantuml import render_puml

puml = """@startuml test-seq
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
}

actor ":NguoiDung" as User
boundary ":XacThucUI" as UI
control ":AuthController" as Ctrl
entity ":USERS" as Table

User -> UI : 1: Chọn Đăng ký và nhập họ tên, email, mật khẩu
activate UI
UI -> Ctrl : 2: guiYeuCauDangKy(hoTen, email, matKhau)
activate Ctrl
Ctrl -> Ctrl : 3: kiemTraDinhDang(email, matKhau)
Ctrl -> Table : 4: timTheoEmail(email)
activate Table
Table --> Ctrl : 5: traVeKetQua
deactivate Table
Ctrl -> Ctrl : 6: bamMatKhauBCrypt(matKhau)
Ctrl -> Table : 7: taoNguoiDung(user)
activate Table
Table --> Ctrl : 8: traVeNguoiDungMoi
deactivate Table
Ctrl --> UI : 9: thongBaoThanhCong("Đăng ký thành công")
UI --> User : 10: Chuyển sang màn hình Đăng nhập
deactivate Ctrl
deactivate UI

User -> UI : 11: Nhập email, mật khẩu và nhấn Đăng nhập
activate UI
UI -> Ctrl : 12: guiYeuCauDangNhap(email, matKhau)
activate Ctrl
Ctrl -> Ctrl : 13: kiemTraSoLanDangNhapSai(email)
Ctrl -> Table : 14: timTheoEmail(email)
activate Table
Table --> Ctrl : 15: traVeThongTinTaiKhoan
deactivate Table
Ctrl -> Ctrl : 16: doiChieuMatKhau(matKhau, hash)
Ctrl -> Ctrl : 17: taoTokenJWT(user)
Ctrl --> UI : 18: traVeTokenJWT(accessToken, refreshToken)
deactivate Ctrl
UI --> User : 19: Lưu phiên làm việc và chuyển tới Dashboard
deactivate UI
@enduml
"""

p = Path("thesis-output/diagrams/export/test-seq.png")
puml_file = Path("thesis-output/diagrams/plantuml/test-seq.puml")
puml_file.write_text(puml, encoding="utf-8")
render_puml(puml_file, p)
with Image.open(p) as im:
    print("Image size:", im.size)
    w_cm = im.size[0] / 200 * 2.54
    h_cm = im.size[1] / 200 * 2.54
    print(f"Dimensions at 200 DPI: {w_cm:.1f} cm x {h_cm:.1f} cm")
