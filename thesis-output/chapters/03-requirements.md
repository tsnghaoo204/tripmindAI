# CHƯƠNG 2. PHÂN TÍCH VÀ ĐẶC TẢ YÊU CẦU HỆ THỐNG TRIPMIND

Phân tích và đặc tả yêu cầu nhằm xác định rõ các chức năng, ràng buộc nghiệp vụ và tác nhân tham gia hệ thống. Chương này trình bày mô tả bài toán, các yêu cầu chức năng và phi chức năng, cùng mô hình hóa và đặc tả chi tiết các nhóm use case cốt lõi của TripMind.

## 2.1. Mô tả bài toán

TripMind hỗ trợ người dùng lập kế hoạch và quản lý trọn vẹn chuyến du lịch tự túc trên một nền tảng thống nhất. Sau khi đăng ký và đăng nhập bằng JWT, người dùng có thể tạo chuyến đi theo biểu mẫu chuẩn hoặc nhập câu mô tả tự nhiên để AI phân tích và điền sẵn điểm đến, thời gian, ngân sách và sở thích.

Trong từng chuyến đi, người dùng theo dõi lịch trình theo ngày kèm bản đồ trực quan, thêm hoặc xóa hoạt động, xem ước tính chi phí, chọn phương án thay thế, quản lý ngân sách chi tiêu và danh sách hành lý gợi ý theo thời tiết. Khi cần hỗ trợ nhanh, người dùng có thể kích hoạt tính năng sinh lịch trình tự động hoặc trò chuyện với trợ lý AI; mọi địa điểm gợi ý đều được kiểm chứng thực tế và mọi thay đổi chỉ áp dụng khi người dùng phê duyệt hoặc hoàn tác an toàn.

Bên cạnh đó, hệ thống cung cấp không gian cộng đồng để tìm kiếm, đánh giá địa điểm, chia sẻ kinh nghiệm, sao chép lịch trình và dùng AI soạn tóm tắt chuyến đi. Quản trị viên có khu vực riêng để quản lý tài khoản, giám sát chuyến đi, biên tập tri thức điểm đến và theo dõi thống kê hoạt động AI.

## 2.2. Yêu cầu của hệ thống TripMind

### 2.2.1. Yêu cầu chức năng

- **Về phía khách:**
  - Đăng ký tài khoản với họ tên, email và mật khẩu; đăng nhập để sử dụng hệ thống.
- **Về phía người dùng:**
  - Quản lý tài khoản: cập nhật họ tên, ảnh đại diện, đổi mật khẩu, đăng xuất.
  - Quản lý chuyến đi: tạo thủ công hoặc phân tích mô tả bằng AI, xem, chỉnh sửa, đổi giai đoạn, nhân bản, xóa và xuất tệp lịch.
  - Quản lý lịch trình: thêm, xóa hoạt động theo ngày, xem bản đồ, ước tính chi phí, chọn phương án thay thế, xem giải thích đề xuất AI.
  - Sinh lịch trình AI: kích hoạt tác vụ sinh lịch trình nền, theo dõi tiến độ và nhận lịch trình đã kiểm chứng.
  - Trợ lý AI: trò chuyện, xem lịch sử, duyệt, từ chối hoặc hoàn tác đề xuất thay đổi.
  - Ngân sách và hành lý: theo dõi dự toán, cảnh báo vượt ngân sách, ghi khoản chi; quản lý danh sách chuẩn bị và nhận gợi ý thông minh.
  - Khám phá và cộng đồng: tìm địa điểm trên bản đồ, lưu và đánh giá địa điểm; xem, đăng bài viết, bình luận, bình chọn, sao chép lịch trình và tạo tóm tắt AI.
- **Về phía quản trị viên** (kế thừa quyền người dùng):
  - Quản lý người dùng: tra cứu, tạo mới, đổi vai trò, khóa hoặc mở khóa, đặt lại mật khẩu, xóa tài khoản.
  - Quản lý chuyến đi: tra cứu, chỉnh sửa thông tin cơ bản và xóa chuyến đi trên hệ thống.
  - Quản lý tri thức điểm đến: thêm, sửa, xóa, bật/tắt mục tri thức và trích xuất từ bài viết cộng đồng.
  - Giám sát AI: xem thống kê lượt hỏi, lượng token tiêu thụ, tỷ lệ lỗi và nhật ký gọi công cụ.

Danh mục yêu cầu chức năng được chuẩn hóa thành 11 nhóm yêu cầu tại Bảng {tab:T-REQ-FUNC}.

@table[T-REQ-FUNC]{Tổng hợp danh mục yêu cầu chức năng của hệ thống TripMind}{1.8,4.0,3.2,7.0}
| Mã | Nhóm chức năng | Tác nhân | Nội dung yêu cầu cốt lõi |
|---|---|---|---|
| FR01 | Đăng ký & Đăng nhập | Khách, Người dùng | Đăng ký email mới, đăng nhập nhận mã JWT, tạm khóa khi nhập sai liên tiếp. |
| FR02 | Hồ sơ & Bảo mật | Người dùng | Xem/sửa họ tên, ảnh đại diện, sở thích mặc định; đổi mật khẩu và hủy phiên cũ. |
| FR03 | Quản lý chuyến đi | Người dùng | Tạo mới thủ công hoặc bóc tách từ mô tả tự do, sửa giai đoạn, nhân bản, xóa, xuất tệp lịch. |
| FR04 | Lịch trình & Bản đồ | Người dùng | Thêm, sửa, xóa, sắp xếp thứ tự hoạt động theo ngày, xem lộ trình bản đồ và phương án thay thế. |
| FR05 | Sinh lịch trình AI | Người dùng | Khởi tạo tác vụ sinh lịch trình nền theo ngữ cảnh, kiểm chứng điểm thực và khống chế trần vượt ngân sách. |
| FR06 | Trợ lý AI hội thoại | Người dùng | Trò chuyện theo thời gian thực qua SSE, xem đề xuất thay đổi, chênh lệch chi phí và hoàn tác trong 10 phút. |
| FR07 | Quản lý ngân sách | Người dùng | Theo dõi dự toán hoạt động, hạn mức chi mỗi ngày, ghi, sửa, xóa khoản chi và cảnh báo ngưỡng chi. |
| FR08 | Danh sách chuẩn bị | Người dùng | Tạo, đánh dấu, xóa việc cần chuẩn bị và nhận gợi ý tự động dựa theo thời tiết, hồ sơ đoàn đi. |
| FR09 | Khám phá địa điểm | Khách, Người dùng | Tìm kiếm địa điểm thực trên bản đồ, lưu địa điểm yêu thích và đánh giá chất lượng điểm đến. |
| FR10 | Cộng đồng du lịch | Khách, Người dùng | Đọc bài chia sẻ, viết bài mới hoặc tạo bản nháp tổng kết bằng AI, bình luận, bình chọn, sao chép lịch trình. |
| FR11 | Quản trị hệ thống | Quản trị viên | Quản lý tài khoản, khóa mở người dùng, chỉnh sửa/xóa chuyến đi, quản trị kho tri thức và thống kê AI. |

### 2.2.2. Yêu cầu phi chức năng

- **Giao diện người dùng:**
  - Hỗ trợ tiếng Việt, hiển thị đáp ứng trên máy tính và di động, có chế độ sáng/tối.
  - Phản hồi rõ trạng thái tải, lỗi, hộp thoại xác nhận khi xóa và hiển thị tiến độ thời gian thực cho tác vụ AI.
- **Bảo mật hệ thống:**
  - Xác thực JWT thời hạn 24 giờ, băm mật khẩu BCrypt, thu hồi phiên cũ khi đổi mật khẩu hoặc khóa tài khoản.
  - Phân quyền theo vai trò và quyền sở hữu; truy cập dữ liệu người khác trả về không tồn tại để tránh rò rỉ thông tin.
  - Giới hạn 120 yêu cầu mỗi phút cho API chung, 20 lượt AI mỗi giờ và khóa tạm khi đăng nhập sai 5 lần trong 5 phút.
- **An toàn và độ tin cậy của AI:**
  - AI không tự ghi dữ liệu; thay đổi phải qua đề xuất được duyệt và cho phép hoàn tác trong 10 phút.
  - Kiểm soát dự toán lịch trình AI bám sát ngân sách người dùng đặt (với VND chỉ cho phép chênh lệch vượt tối đa từ 1 đến 3 triệu VND so với ngân sách gốc, tự điều chỉnh các khoản cao hơn trước khi đóng gói đề xuất).
  - Địa điểm sử dụng phải được kiểm chứng có thật; khi dịch vụ AI gián đoạn, hệ thống vẫn chạy ổn định kèm phương án dự phòng.
- **Hiệu năng và mở rộng:**
  - Tác vụ sinh lịch trình chạy nền qua hàng đợi có cơ chế phục hồi tác vụ treo.
  - Lưu bộ đệm dự báo thời tiết, kết quả tìm địa điểm; máy chủ không lưu trạng thái phiên để dễ mở rộng.

Các yêu cầu phi chức năng trọng tâm được tóm tắt tại Bảng {tab:T-REQ-NF}.

@table[T-REQ-NF]{Tổng hợp yêu cầu phi chức năng của hệ thống TripMind}{1.8,3.6,10.6}
| Mã | Nhóm tiêu chí | Chỉ tiêu kiểm soát |
|---|---|---|
| NFR01 | Khả năng sử dụng | Giao diện tiếng Việt thống nhất, đáp ứng đa màn hình, thông báo trạng thái rõ ràng. |
| NFR02 | Xác thực & Thu hồi | Mật khẩu băm BCrypt, mã JWT hạn 24 giờ, vô hiệu hóa tức thì qua số phiên bản khi đổi mật khẩu hoặc khóa. |
| NFR03 | Chống lạm dụng API | Giới hạn 120 yêu cầu/phút, 20 lượt AI/giờ, khóa tạm đăng nhập sau 5 lần sai/email hoặc 20 lần/IP. |
| NFR04 | An toàn tác tử AI | Tối đa 8 vòng gọi công cụ và 60 giây thực thi; ép kiểm chứng địa điểm; kiểm soát trần vượt ngân sách. |
| NFR05 | Toàn vẹn dữ liệu | Kiểm tra sở hữu phía máy chủ, khóa ngoại chặt chẽ, mã định danh chuỗi có tiền tố rõ ràng theo thực thể. |
| NFR06 | Sẵn sàng & Phục hồi | Hàng đợi Redis chạy nền cho sinh lịch trình, quét phục hồi tác vụ treo và hết hạn đề xuất mỗi phút. |

## 2.3. Mô hình hóa và mô tả các chức năng

### 2.3.1. Mô hình hóa

#### 2.3.1.1. Mô hình use case tổng quan

Hệ thống gồm ba tác nhân chính là Khách, Người dùng và Quản trị viên (kế thừa quyền nhau), cùng ba tác nhân phụ là Dịch vụ LLM (qua 9router), Google Places và Open-Meteo. Toàn bộ chức năng được chia thành 6 nhóm use case lớn như minh họa tại Hình {fig:DGM-UC-001-tong-quan}.

@fig{DGM-UC-001-tong-quan}{Biểu đồ use case tổng quan}

#### 2.3.1.2. Mô hình use case phía người dùng

@fig{DGM-UC-002-nguoi-dung}{Biểu đồ use case tổng quan phía người dùng}

- Xác thực và quản lý tài khoản: đăng ký, đăng nhập, đăng xuất và quản lý hồ sơ cá nhân.
- Quản lý chuyến đi và lịch trình: tạo chuyến đi, tùy chỉnh hoạt động theo ngày trên bản đồ, xuất tệp lịch.
- Trợ lý AI lập và điều chỉnh lịch trình: sinh lịch trình tự động, hội thoại và xử lý đề xuất thay đổi.
- Quản lý ngân sách và chuẩn bị hành lý: theo dõi chi tiêu, danh sách đồ dùng và gợi ý theo thời tiết.
- Khám phá địa điểm và cộng đồng: tìm, lưu, đánh giá địa điểm; chia sẻ bài viết và sao chép lịch trình.

#### 2.3.1.3. Mô hình use case phía quản trị

@fig{DGM-UC-003-quan-tri}{Biểu đồ use case tổng quan phía quản trị viên}

- Quản lý người dùng: tra cứu, tạo mới, đổi vai trò, khóa/mở khóa, đặt lại mật khẩu và xóa tài khoản.
- Quản lý chuyến đi: tra cứu, chỉnh sửa thông tin cơ bản và xóa chuyến đi toàn hệ thống.
- Quản lý tri thức điểm đến: thêm, sửa, xóa, bật/tắt và trích xuất tri thức từ bài viết cộng đồng.
- Giám sát AI: theo dõi lượt tương tác, lượng token, tỷ lệ lỗi và nhật ký gọi công cụ.

### 2.3.2. Mô tả các chức năng

#### 2.3.2.1. Mô tả chức năng "Khám phá địa điểm & Chia sẻ kinh nghiệm"

@usecase[UC01]{Mô tả chức năng "Khám phá địa điểm & Chia sẻ kinh nghiệm"}
name: Khám phá địa điểm & Chia sẻ kinh nghiệm
code: UC_01
actors: Khách vãng lai, Người dùng, Quản trị viên; tác nhân phụ: Google Places
desc: Tìm kiếm, lưu và đánh giá địa điểm du lịch; xem, đăng bài viết cộng đồng, bình chọn, tạo bài tổng kết bằng AI và sao chép lịch trình sang chuyến đi mới.
trigger: Tác nhân mở màn hình Khám phá địa điểm hoặc Cộng đồng du lịch.
pre: Xem và tìm kiếm là công khai; lưu địa điểm, đánh giá, đăng bài và sao chép yêu cầu đăng nhập.
main:
1 | Tác nhân | Nhập từ khóa tìm kiếm hoặc chọn bộ lọc điểm đến.
2 | Hệ thống | Truy vấn dữ liệu địa điểm, lưu bộ đệm và hiển thị danh sách kèm vị trí trên bản đồ.
3 | Người dùng | Lưu địa điểm yêu thích hoặc đánh giá địa điểm của chuyến đi đã hoàn thành.
4 | Hệ thống | Ghi nhận trạng thái lưu hoặc đánh giá để phục vụ cá nhân hóa gợi ý.
5 | Người dùng | Xem bài viết cộng đồng, bình luận, bình chọn hoặc tạo bài chia sẻ mới.
6 | Hệ thống | Với bài viết mới: gọi AI soạn bản nháp tổng kết từ chuyến đi hoặc tiếp nhận nội dung nhập tay.
7 | Người dùng | Đăng bài viết lên bảng tin hoặc chọn sao chép lịch trình từ bài viết sang chuyến đi mới.
8 | Hệ thống | Xuất bản bài viết hoặc khởi tạo chuyến đi mới với các ngày lịch trình tương ứng.
alt:
2a | Hệ thống | Dịch vụ tìm kiếm địa điểm gặp sự cố: chuyển sang tra cứu danh mục địa điểm nội bộ.
6a | Hệ thống | Dịch vụ AI tổng hợp bài viết lỗi: hiển thị khung soạn thảo kèm thông tin chuyến đi thô để người dùng tự chỉnh sửa.
7a | Hệ thống | Đường dẫn ảnh không hợp lệ: từ chối lưu và thông báo người dùng kiểm tra lại.
post: Địa điểm được tra cứu và lưu trữ; bài viết được đăng tải hoặc chuyến đi mới được sao chép thành công.
@end

@fig{DGM-UC-008-dia-diem-chia-se}{Biểu đồ use case phân rã chức năng "Khám phá địa điểm & Chia sẻ kinh nghiệm"}

#### 2.3.2.2. Mô tả chức năng "Xác thực và quản lý tài khoản"

@usecase[UC02]{Mô tả chức năng "Xác thực và quản lý tài khoản"}
name: Xác thực và quản lý tài khoản
code: UC_02
actors: Khách vãng lai, Người dùng, Quản trị viên
desc: Đăng ký tài khoản, xác thực đăng nhập, cấp phát mã phiên JWT, đăng xuất, cập nhật hồ sơ cá nhân và đổi mật khẩu an toàn.
trigger: Tác nhân thực hiện đăng ký, đăng nhập, đăng xuất hoặc cập nhật hồ sơ.
pre: Đăng ký: email chưa tồn tại. Đăng nhập: tài khoản đang hoạt động. Cập nhật hồ sơ: đã đăng nhập.
main:
1 | Tác nhân | Nhập thông tin đăng ký hoặc thông tin đăng nhập (email, mật khẩu).
2 | Hệ thống | Kiểm tra cú pháp dữ liệu và đối chiếu cơ sở dữ liệu.
3 | Hệ thống | Đăng ký: băm mật khẩu BCrypt và lưu tài khoản. Đăng nhập: kiểm tra giới hạn thử sai và cấp mã phiên JWT.
4 | Người dùng | Điều hướng vào giao diện chính sau khi xác thực thành công.
5 | Người dùng | Cập nhật họ tên, ảnh đại diện hoặc nhập mật khẩu cũ và mới để đổi mật khẩu.
6 | Hệ thống | Lưu thông tin mới, tăng số phiên bản mã để vô hiệu hóa các phiên cũ khi đổi mật khẩu.
7 | Người dùng | Chọn đăng xuất khi kết thúc phiên làm việc.
8 | Hệ thống | Xóa phiên đăng nhập trên trình duyệt và chuyển về trang đăng nhập.
alt:
2a | Hệ thống | Email đã tồn tại hoặc dữ liệu sai định dạng: thông báo lỗi cụ thể.
3a | Hệ thống | Sai mật khẩu quá 5 lần trong 5 phút: tạm khóa đăng nhập theo thời gian quy định.
3b | Hệ thống | Tài khoản đang bị khóa: từ chối đăng nhập và hiển thị thông báo.
post: Tài khoản được tạo hoặc cập nhật; phiên làm việc được cấp phát hoặc thu hồi an toàn.
@end

@fig{DGM-UC-004-xac-thuc}{Biểu đồ use case phân rã chức năng "Xác thực và quản lý tài khoản"}

#### 2.3.2.3. Mô tả chức năng "Quản lý chuyến đi và lịch trình"

@usecase[UC03]{Mô tả chức năng "Quản lý chuyến đi và lịch trình"}
name: Quản lý chuyến đi và lịch trình
code: UC_03
actors: Người dùng
desc: Khởi tạo chuyến đi thủ công hoặc phân tích mô tả bằng AI, quản lý danh sách chuyến đi, tùy chỉnh hoạt động theo ngày, xem phương án thay thế và xuất tệp lịch.
trigger: Người dùng nhấn tạo chuyến đi hoặc mở chi tiết một chuyến đi.
pre: Người dùng đã đăng nhập vào hệ thống.
main:
1 | Người dùng | Nhập câu mô tả tự nhiên để AI bóc tách thông tin hoặc điền trực tiếp vào biểu mẫu.
2 | Hệ thống | Điền sẵn thông tin điểm đến, thời gian, ngân sách và kiểm tra tính hợp lệ ngày đi.
3 | Người dùng | Xác nhận khởi tạo chuyến đi mới.
4 | Hệ thống | Lưu chuyến đi và tự động tạo danh sách các ngày hành trình tương ứng.
5 | Người dùng | Mở chi tiết chuyến đi, theo dõi dòng thời gian hoạt động và bản đồ theo ngày.
6 | Người dùng | Thêm, xóa hoạt động, xem gợi ý chi phí hoặc chọn địa điểm thay thế phù hợp ngân sách.
7 | Hệ thống | Cập nhật hoạt động, tính lại tổng chi phí và thời gian di chuyển giữa các điểm.
8 | Người dùng | Nhân bản chuyến đi sang ngày mới hoặc xuất tệp lịch iCalendar.
alt:
2a | Hệ thống | Dịch vụ AI phân tích mô tả lỗi: chuyển sang phương án bóc tách dự phòng hoặc nhập biểu mẫu thủ công.
4a | Hệ thống | Ngày kết thúc không hợp lệ hoặc độ dài quá 30 ngày: từ chối tạo và báo lỗi.
6a | Hệ thống | Khung giờ hoạt động không hợp lệ hoặc xung đột: cảnh báo để người dùng điều chỉnh.
post: Chuyến đi và lịch trình được khởi tạo, cập nhật hoặc xuất tệp lịch thành công.
@end

@fig{DGM-UC-005-chuyen-di-lich-trinh}{Biểu đồ use case phân rã chức năng "Quản lý chuyến đi và lịch trình"}

#### 2.3.2.4. Mô tả chức năng "Trợ lý AI lập và điều chỉnh lịch trình"

@usecase[UC04]{Mô tả chức năng "Trợ lý AI lập và điều chỉnh lịch trình"}
name: Trợ lý AI lập và điều chỉnh lịch trình
code: UC_04
actors: Người dùng; tác nhân phụ: Dịch vụ LLM (9router), Google Places, Open-Meteo
desc: Tự động sinh lịch trình từ địa điểm có thật kết hợp thời tiết và tri thức điểm đến; trò chuyện với trợ lý AI và duyệt, hoàn tác đề xuất thay đổi an toàn.
trigger: Người dùng chọn sinh lịch trình AI hoặc gửi tin nhắn trong khung trò chuyện.
pre: Người dùng là chủ sở hữu chuyến đi; dịch vụ AI đã cấu hình khóa truy cập.
main:
1 | Người dùng | Nhấn sinh lịch trình tự động hoặc gửi yêu cầu điều chỉnh vào khung trò chuyện AI.
2 | Hệ thống | Kiểm tra quyền sở hữu, hạn mức sử dụng AI và khởi tạo luồng xử lý.
3 | Hệ thống | Thu thập địa điểm thực, dự báo thời tiết, tri thức điểm đến và danh sách loại trừ.
4 | Hệ thống | Gửi ngữ cảnh qua 9router tới mô hình AI, thực thi vòng lặp công cụ nghiệp vụ có giới hạn.
5 | Hệ thống | Kiểm chứng địa điểm thực tế, chuẩn hóa chi phí theo trần vượt ngân sách cho phép, đóng gói đề xuất và truyền luồng sự kiện về giao diện.
6 | Người dùng | Xem trước thay đổi, chênh lệch chi phí và chọn áp dụng hoặc từ chối đề xuất.
7 | Hệ thống | Cập nhật lịch trình tương ứng và lưu nhật ký phục vụ hoàn tác.
8 | Người dùng | Có thể hoàn tác trong vòng 10 phút để khôi phục trạng thái trước khi áp dụng.
alt:
1a | Hệ thống | Lịch trình đã có hoạt động khi yêu cầu sinh mới: từ chối thao tác để tránh mất dữ liệu.
5a | Hệ thống | Mô hình trả về kết quả lỗi hoặc mất kết nối: hủy tác vụ và thông báo người dùng thử lại.
8a | Hệ thống | Quá 10 phút hoặc có đề xuất mới hơn đã áp dụng: từ chối hoàn tác và giữ nguyên lịch trình.
post: Lịch trình được sinh tự động từ địa điểm thực; đề xuất qua AI được duyệt hoặc hoàn tác an toàn.
@end

@fig{DGM-UC-006-tro-ly-ai}{Biểu đồ use case phân rã chức năng "Trợ lý AI lập và điều chỉnh lịch trình"}

#### 2.3.2.5. Mô tả chức năng "Quản lý ngân sách và chuẩn bị hành lý"

@usecase[UC05]{Mô tả chức năng "Quản lý ngân sách và chuẩn bị hành lý"}
name: Quản lý ngân sách và chuẩn bị hành lý
code: UC_05
actors: Người dùng; tác nhân phụ: Open-Meteo
desc: Quản lý dự toán, chi phí ước tính, khoản chi thực tế, cảnh báo vượt ngân sách và danh sách đồ dùng kèm gợi ý thông minh theo thời tiết.
trigger: Người dùng mở thẻ Ngân sách & Chi tiêu hoặc Danh sách chuẩn bị.
pre: Người dùng là chủ sở hữu chuyến đi.
main:
1 | Người dùng | Mở thẻ Ngân sách hoặc Danh sách chuẩn bị trong chuyến đi.
2 | Hệ thống | Tổng hợp ngân sách, chi phí ước tính, số tiền đã chi và hạn mức chi mỗi ngày.
3 | Người dùng | Thêm khoản chi tiêu thực tế hoặc bổ sung đầu việc cần chuẩn bị.
4 | Hệ thống | Kiểm tra tính hợp lệ của số tiền, tiền tệ, lưu dữ liệu và tính lại số dư.
5 | Người dùng | Chọn nhận gợi ý chuẩn bị thông minh.
6 | Hệ thống | Kết hợp dự báo thời tiết, thời lượng và thông tin đoàn đi để đề xuất danh mục phù hợp.
7 | Người dùng | Chọn các mục gợi ý mong muốn để thêm vào danh sách chính thức.
8 | Người dùng | Đánh dấu hoàn thành các mục chuẩn bị hoặc xóa khoản chi khi cần điều chỉnh.
alt:
2a | Hệ thống | Tổng chi vượt 90% hoặc vượt ngân sách: hiển thị cảnh báo nổi bật trên giao diện.
4a | Hệ thống | Số tiền âm hoặc sai đơn vị tiền tệ: từ chối lưu và yêu cầu nhập lại.
6a | Hệ thống | Dịch vụ thời tiết không khả dụng: bỏ qua nhóm quy tắc thời tiết và vẫn gợi ý theo quy tắc chung.
post: Khoản chi tiêu và danh sách chuẩn bị được cập nhật chính xác.
@end

@fig{DGM-UC-007-ngan-sach-hanh-ly}{Biểu đồ use case phân rã chức năng "Quản lý ngân sách và chuẩn bị hành lý"}

#### 2.3.2.6. Mô tả chức năng "Quản trị hệ thống"

@usecase[UC06]{Mô tả chức năng "Quản trị hệ thống"}
name: Quản trị hệ thống
code: UC_06
actors: Quản trị viên
desc: Quản lý tài khoản người dùng, giám sát chuyến đi toàn hệ thống, biên tập kho tri thức điểm đến và theo dõi thống kê vận hành AI.
trigger: Quản trị viên truy cập trang Quản trị hệ thống.
pre: Đã đăng nhập với vai trò Quản trị viên.
main:
1 | Quản trị viên | Truy cập bảng điều khiển quản trị để xem người dùng, chuyến đi hoặc tri thức điểm đến.
2 | Hệ thống | Xác thực quyền quản trị và hiển thị dữ liệu quản lý tương ứng.
3 | Quản trị viên | Tạo, đổi vai trò, khóa/mở khóa, đặt lại mật khẩu hoặc xóa tài khoản người dùng.
4 | Hệ thống | Cập nhật cơ sở dữ liệu và vô hiệu hóa phiên của tài khoản bị khóa hoặc đổi mật khẩu.
5 | Quản trị viên | Thêm, sửa, bật/tắt mục tri thức hoặc chọn trích xuất tri thức từ bài viết cộng đồng.
6 | Hệ thống | Gọi AI tổng hợp bài viết thành bản nháp tri thức chuẩn hóa để quản trị viên duyệt lưu.
7 | Quản trị viên | Xem khu vực giám sát AI gồm lượt hội thoại, lượng token, tỷ lệ lỗi và nhật ký công cụ.
8 | Hệ thống | Tổng hợp và hiển thị số liệu vận hành theo thời gian thực.
alt:
1a | Hệ thống | Người dùng không có quyền quản trị: từ chối truy cập và chuyển hướng về trang chủ.
3a | Hệ thống | Quản trị viên tự khóa hoặc tự xóa chính mình: chặn thao tác để đảm bảo an toàn.
6a | Hệ thống | Dịch vụ AI trích xuất gặp lỗi: trả về thông báo để quản trị viên tự biên tập thủ công.
post: Dữ liệu người dùng, chuyến đi và tri thức điểm đến được cập nhật; thống kê AI được ghi nhận đầy đủ.
@end

@fig{DGM-UC-009-quan-tri}{Biểu đồ use case phân rã chức năng "Quản trị hệ thống"}
