import sys
import os
sys.path.insert(0, 'thesis-output/scripts')
from render_plantuml import render_puml

test_act = """@startuml test_act
skinparam shadowing false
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

|Người dùng|
start
:Mở trang đăng ký;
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
  :Kiểm tra email đã tồn tại trong CSDL;
  if (Email đã tồn tại?) then (Có)
    :Thông báo email đã được sử dụng;
    |Người dùng|
    :Hiển thị thông báo trùng email;
    stop
  else (Không)
    |Hệ thống|
    :Băm mật khẩu bằng BCrypt;
    :Lưu tài khoản mới với vai trò USER;
    :Thông báo đăng ký thành công;
    |Người dùng|
    :Chuyển hướng sang màn hình Đăng nhập;
    stop
  endif
endif
@enduml"""

with open('thesis-output/diagrams/test/test_act.puml', 'w', encoding='utf-8') as f:
    f.write(test_act)

render_puml('thesis-output/diagrams/test/test_act.puml', 'thesis-output/diagrams/test/test_act.png')
