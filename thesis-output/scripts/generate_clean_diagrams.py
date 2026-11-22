"""
Script sinh biểu đồ Chương 3 chuẩn xác theo code và phản hồi người dùng:
1. Operator chỉ là () rỗng, KHÔNG CÓ tham số bên trong.
2. Tên nút bấm (Actor -> UI) khớp 100% với giao diện Frontend:
   - "Đăng ký tài khoản", "Đăng nhập"
   - "Phân tích & Điền", "Khởi tạo chuyến đi"
   - "Thêm vào ngày"
   - "Sinh lịch trình AI"
   - "Gửi", "Áp dụng"
   - "AI soạn nội dung", "Đăng bài"
   - "Trích xuất tri thức", "Xác nhận lưu vào Dataset"
3. Tên hàm (UI -> Controller) khớp 100% với Backend Controllers:
   - AuthController: register(), login()
   - TripController: parsePrompt(), createTrip()
   - ItineraryController: searchPlaces(), addActivity()
   - AiTripPlannerController: generateItinerary(), streamGenerationStatus()
   - AiChatAssistantController: chat(), apply()
   - CommunityPostController: generateTripRecap(), createPost()
   - AdminController: extractKnowledge(), createKnowledge()
4. Tuyệt đối KHÔNG có ô khung: loop, alt, opt, group... trong biểu đồ tuần tự.
5. Tiêu đề ảnh tuần tự KHÔNG CÓ (Phần ...: ). Mỗi chức năng là 1 biểu đồ tuần tự duy nhất.
6. Tuyệt đối KHÔNG dùng Service trong biểu đồ tuần tự; tầng điều khiển là Controller nói chung.
"""
from pathlib import Path
import sys
from concurrent.futures import ThreadPoolExecutor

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
}
"""

diagrams = {}

# ==============================================================================
# 1. XÁC THỰC NGƯỜI DÙNG
# ==============================================================================
diagrams["DGM-SEQ-001-xac-thuc.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":XacThucUI" as UI
control ":AuthController" as Ctrl
entity ":USERS" as Table

User -> UI : 1: Nhập thông tin và nhấn nút "Đăng ký tài khoản"
activate UI
UI -> Ctrl : 2: register()
activate Ctrl
Ctrl -> Ctrl : 3: kiemTraDinhDang()
Ctrl -> Table : 4: timTheoEmail()
activate Table
Table --> Ctrl : 5: traVeKetQua
deactivate Table
Ctrl -> Ctrl : 6: bamMatKhauBCrypt()
Ctrl -> Table : 7: taoNguoiDung()
activate Table
Table --> Ctrl : 8: traVeNguoiDungMoi
deactivate Table
Ctrl --> UI : 9: thongBaoThanhCong()
UI --> User : 10: Chuyển sang màn hình Đăng nhập
deactivate Ctrl
deactivate UI

User -> UI : 11: Nhập email, mật khẩu và nhấn nút "Đăng nhập"
activate UI
UI -> Ctrl : 12: login()
activate Ctrl
Ctrl -> Ctrl : 13: kiemTraSoLanDangNhapSai()
Ctrl -> Table : 14: timTheoEmail()
activate Table
Table --> Ctrl : 15: traVeThongTinTaiKhoan
deactivate Table
Ctrl -> Ctrl : 16: doiChieuMatKhau()
Ctrl -> Ctrl : 17: taoTokenJWT()
Ctrl --> UI : 18: traVeTokenJWT()
deactivate Ctrl
UI --> User : 19: Lưu phiên làm việc và chuyển tới Dashboard
deactivate UI
@enduml
"""

# ==============================================================================
# 2. TẠO CHUYẾN ĐI
# ==============================================================================
diagrams["DGM-SEQ-002-tao-chuyen-di.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":ChuyenDiUI" as UI
control ":TripController" as Ctrl
entity ":DESTINATIONS" as DestTable
entity ":TRIPS" as TripTable
entity ":ITINERARY_DAYS" as DayTable

User -> UI : 1: Nhập câu mô tả chuyến đi và nhấn nút "Phân tích & Điền"
activate UI
UI -> Ctrl : 2: parsePrompt()
activate Ctrl
Ctrl -> Ctrl : 3: kiemTraHanMucAI()
Ctrl -> Ctrl : 4: goiLlmBocTachThucThe()
Ctrl --> UI : 5: traVeThongTinGoiY()
deactivate Ctrl
UI --> User : 6: Điền sẵn thông tin lên biểu mẫu tạo chuyến đi
deactivate UI

User -> UI : 7: Kiểm tra, chỉnh sửa thông tin và nhấn nút "Khởi tạo chuyến đi"
activate UI
UI -> Ctrl : 8: createTrip()
activate Ctrl
Ctrl -> DestTable : 9: timKiemDiemDenTheoId()
activate DestTable
DestTable --> Ctrl : 10: traVeThongTinDiemDen
deactivate DestTable
Ctrl -> Ctrl : 11: kiemTraTinhHopLe()
Ctrl -> TripTable : 12: luuChuyenDi()
activate TripTable
TripTable --> Ctrl : 13: traVeChuyenDiMoi
deactivate TripTable
Ctrl -> DayTable : 14: khoiTaoDanhSachNgayLichTrinh()
activate DayTable
DayTable --> Ctrl : 15: xacNhanKhoiTao
deactivate DayTable
Ctrl --> UI : 16: thongBaoTaoThanhCong()
deactivate Ctrl
UI --> User : 17: Chuyển hướng tới màn hình Chi tiết chuyến đi
deactivate UI
@enduml
"""

# ==============================================================================
# 3. THÊM HOẠT ĐỘNG VÀO LỊCH TRÌNH
# ==============================================================================
diagrams["DGM-SEQ-003-them-hoat-dong.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":LichTrinhUI" as UI
control ":ItineraryController" as Ctrl
entity ":PLACES" as PlaceTable
entity ":ITINERARY_DAYS" as DayTable
entity ":ACTIVITIES" as ActTable

User -> UI : 1: Chọn ngày, nhấn nút "Thêm hoạt động" và nhập từ khóa tìm kiếm
activate UI
UI -> Ctrl : 2: searchPlaces()
activate Ctrl
Ctrl -> PlaceTable : 3: timTheoTenVaDanhMuc()
activate PlaceTable
PlaceTable --> Ctrl : 4: traVeDanhSachDiaDiem
deactivate PlaceTable
Ctrl --> UI : 5: traVeKetQuaTimKiem()
deactivate Ctrl
UI --> User : 6: Hiển thị danh sách địa điểm gợi ý
deactivate UI

User -> UI : 7: Chọn địa điểm, nhập khung giờ và nhấn nút "Thêm vào ngày"
activate UI
UI -> Ctrl : 8: addActivity()
activate Ctrl
Ctrl -> DayTable : 9: kiemTraNgayThuocChuyenDi()
activate DayTable
DayTable --> Ctrl : 10: traVeThongTinNgay
deactivate DayTable
Ctrl -> Ctrl : 11: kiemTraKhungGioHopLe()
Ctrl -> ActTable : 12: layDanhSachHoatDongTrongNgay()
activate ActTable
ActTable --> Ctrl : 13: traVeDanhSachHienTai
deactivate ActTable
Ctrl -> Ctrl : 14: tinhToanThuTuSapXep()
Ctrl -> ActTable : 15: luuHoatDongMoi()
activate ActTable
ActTable --> Ctrl : 16: traVeHoatDongMoi
deactivate ActTable
Ctrl --> UI : 17: thongBaoThanhCong()
deactivate Ctrl
UI --> User : 18: Cập nhật dòng thời gian lịch trình ngày
deactivate UI
@enduml
"""

# ==============================================================================
# 4. SINH LỊCH TRÌNH TỰ ĐỘNG BẰNG AI
# ==============================================================================
diagrams["DGM-SEQ-004-sinh-lich-trinh.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":LichTrinhUI" as UI
control ":AiTripPlannerController" as Ctrl
entity ":DESTINATION_KNOWLEDGE" as KnowTable
entity ":ITINERARY_DAYS" as DayTable
entity ":ACTIVITIES" as ActTable

User -> UI : 1: Nhấn nút "Sinh lịch trình AI"
activate UI
UI -> Ctrl : 2: generateItinerary()
activate Ctrl
Ctrl -> Ctrl : 3: kiemTraQuyenVaHanMuc()
Ctrl -> Ctrl : 4: khoiTaoTacVuSinhLichTrinhNen()
Ctrl --> UI : 5: xacNhanTiepNhan()
deactivate Ctrl
UI -> Ctrl : 6: streamGenerationStatus()
activate Ctrl

Ctrl -> KnowTable : 7: layTriThucDiemDen()
activate KnowTable
KnowTable --> Ctrl : 8: traVeDanhSachTriThuc
deactivate KnowTable
Ctrl -> Ctrl : 9: tongHopNguCanhVaGoiLLM()
Ctrl -> Ctrl : 10: kiemChungDiaDiemThucTe()
Ctrl -> DayTable : 11: layDanhSachNgay()
activate DayTable
DayTable --> Ctrl : 12: traVeDanhSachNgay
deactivate DayTable
Ctrl -> ActTable : 13: luuToanBoHoatDong()
activate ActTable
ActTable --> Ctrl : 14: xacNhanLuuThanhCong
deactivate ActTable
Ctrl --> UI : 15: truyenPhatDuLieuSSE()
deactivate Ctrl
UI --> User : 16: Hiển thị toàn bộ lịch trình gợi ý lên giao diện
deactivate UI
@enduml
"""

# ==============================================================================
# 5. TRÒ CHUYỆN VỚI TRỢ LÝ AI VÀ ÁP DỤNG ĐỀ XUẤT
# ==============================================================================
diagrams["DGM-SEQ-005-tro-ly-ai.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":TroLyAiUI" as UI
control ":AiChatAssistantController" as Ctrl
entity ":MESSAGES" as MsgTable
entity ":AI_PROPOSALS" as PropTable
entity ":ACTIVITIES" as ActTable

User -> UI : 1: Nhập câu hỏi yêu cầu điều chỉnh lịch trình và nhấn nút "Gửi"
activate UI
UI -> Ctrl : 2: chat()
activate Ctrl
Ctrl -> MsgTable : 3: luuTinNhanNguoiDung()
activate MsgTable
MsgTable --> Ctrl : 4: xacNhanLuu
deactivate MsgTable
Ctrl -> Ctrl : 5: thucThiVongLapCongCuLLM()
Ctrl -> PropTable : 6: taoDeXuatThayDoi()
activate PropTable
PropTable --> Ctrl : 7: traVeDeXuat
deactivate PropTable
Ctrl -> MsgTable : 8: luuTinNhanPhanHoi()
activate MsgTable
MsgTable --> Ctrl : 9: xacNhanLuu
deactivate MsgTable
Ctrl --> UI : 10: hienThiCauTraLoiVaDeXuat()
deactivate Ctrl
UI --> User : 11: Hiển thị phản hồi kèm thẻ đề xuất thay đổi
deactivate UI

User -> UI : 12: Xem chi tiết thay đổi và nhấn nút "Áp dụng"
activate UI
UI -> Ctrl : 13: apply()
activate Ctrl
Ctrl -> PropTable : 14: capNhatTrangThaiDeXuat()
activate PropTable
PropTable --> Ctrl : 15: traVeChiTietThayDoi
deactivate PropTable
Ctrl -> ActTable : 16: capNhatLichTrinhChuyenDi()
activate ActTable
ActTable --> Ctrl : 17: xacNhanCapNhat
deactivate ActTable
Ctrl --> UI : 18: thongBaoApDungThanhCong()
deactivate Ctrl
UI --> User : 19: Tự động cập nhật lại lịch trình trên màn hình
deactivate UI
@enduml
"""

# ==============================================================================
# 6. CHIA SẺ BÀI VIẾT CỘNG ĐỒNG
# ==============================================================================
diagrams["DGM-SEQ-006-cong-dong.puml"] = SKIN_SEQ + """
actor ":NguoiDung" as User
boundary ":CongDongUI" as UI
control ":CommunityPostController" as Ctrl
entity ":TRIPS" as TripTable
entity ":BLOG_POSTS" as BlogTable

User -> UI : 1: Chọn chuyến đi đã kết thúc và nhấn nút "AI soạn nội dung"
activate UI
UI -> Ctrl : 2: generateTripRecap()
activate Ctrl
Ctrl -> TripTable : 3: layThongTinChiTietChuyenDi()
activate TripTable
TripTable --> Ctrl : 4: traVeLichTrinhVaChiPhi
deactivate TripTable
Ctrl -> Ctrl : 5: sinhNoiDungReview()
Ctrl --> UI : 6: traVeBanNhap()
deactivate Ctrl
UI --> User : 7: Điền sẵn bài viết lên khung soạn thảo
deactivate UI

User -> UI : 8: Chỉnh sửa nội dung, thêm ảnh và nhấn nút "Đăng bài"
activate UI
UI -> Ctrl : 9: createPost()
activate Ctrl
Ctrl -> Ctrl : 10: kiemTraDinhDangVaTuCam()
Ctrl -> BlogTable : 11: luuBaiVietMoi()
activate BlogTable
BlogTable --> Ctrl : 12: traVeBaiVietMoi
deactivate BlogTable
Ctrl --> UI : 13: thongBaoDangThanhCong()
deactivate Ctrl
UI --> User : 14: Hiển thị bài viết mới lên bảng tin cộng đồng
deactivate UI
@enduml
"""

# ==============================================================================
# 7. QUẢN TRỊ TRI THỨC ĐIỂM ĐẾN
# ==============================================================================
diagrams["DGM-SEQ-007-tri-thuc.puml"] = SKIN_SEQ + """
actor ":QuanTriVien" as Admin
boundary ":QuanTriUI" as UI
control ":AdminController" as Ctrl
entity ":BLOG_POSTS" as BlogTable
entity ":DESTINATION_KNOWLEDGE" as KnowTable

Admin -> UI : 1: Chọn bài viết chất lượng và nhấn nút "Trích xuất tri thức"
activate UI
UI -> Ctrl : 2: extractKnowledge()
activate Ctrl
Ctrl -> Ctrl : 3: kiemTraQuyenQuanTri()
Ctrl -> BlogTable : 4: layNoiDungBaiViet()
activate BlogTable
BlogTable --> Ctrl : 5: traVeThongTinBaiViet
deactivate BlogTable
Ctrl -> Ctrl : 6: chuanHoaTriThucVaLocDocHai()
Ctrl --> UI : 7: traVeBanNhapKiemDuyet()
deactivate Ctrl
UI --> Admin : 8: Hiển thị biểu mẫu thẩm định tri thức
deactivate UI

Admin -> UI : 9: Chọn độ ưu tiên và nhấn nút "Xác nhận lưu vào Dataset"
activate UI
UI -> Ctrl : 10: createKnowledge()
activate Ctrl
Ctrl -> KnowTable : 11: luuTriThucDiemDen()
activate KnowTable
KnowTable --> Ctrl : 12: traVeTriThucMoi
deactivate KnowTable
Ctrl --> UI : 13: thongBaoLuuThanhCong()
deactivate Ctrl
UI --> Admin : 14: Cập nhật danh mục tri thức điểm đến trên hệ thống
deactivate UI
@enduml
"""

def render_one(name, puml_content):
    puml_path = PUML_DIR / name
    png_name = name.replace(".puml", ".png")
    png_path = EXPORT_DIR / png_name
    puml_path.write_text(puml_content.strip(), encoding="utf-8")
    print(f"Wrote {name}")
    render_puml(puml_path, png_path)

if __name__ == "__main__":
    print(f"Total sequence diagrams to render: {len(diagrams)}")
    with ThreadPoolExecutor(max_workers=4) as executor:
        futures = [executor.submit(render_one, name, content) for name, content in diagrams.items()]
        for f in futures:
            f.result()
    print("Successfully rendered all 7 clean sequence diagrams!")
