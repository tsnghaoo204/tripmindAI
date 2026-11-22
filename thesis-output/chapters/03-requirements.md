# CHƯƠNG 2. PHÂN TÍCH VÀ ĐẶC TẢ YÊU CẦU HỆ THỐNG TRIPMIND

Phân tích và đặc tả yêu cầu là giai đoạn đầu tiên và quan trọng của quy trình phát triển phần mềm, nhằm xác định chính xác hệ thống cần làm gì. Các yêu cầu được thu thập từ quá trình khảo sát cách người dùng lập kế hoạch du lịch, sau đó được phân loại thành yêu cầu chức năng, yêu cầu phi chức năng và được mô hình hóa bằng biểu đồ use case cùng bảng đặc tả chi tiết.

## 2.1. Mô tả bài toán

TripMind là hệ thống web hỗ trợ người dùng lập kế hoạch và quản lý chuyến du lịch tự túc toàn diện. Khách truy cập đăng ký tài khoản và đăng nhập qua cơ chế xác thực JWT để sử dụng đầy đủ các tiện ích. Người dùng quản lý danh sách chuyến đi theo từng giai đoạn (sắp tới, đang diễn ra, hoàn thành) và khởi tạo chuyến đi mới qua biểu mẫu chuẩn hoặc qua câu mô tả tự nhiên để AI tự động phân tích và điền sẵn thông tin về điểm đến, thời gian, ngân sách và sở thích.

Trong trang chi tiết chuyến đi, người dùng theo dõi và tùy chỉnh lịch trình theo từng ngày kết hợp bản đồ trực quan. Hệ thống hỗ trợ thêm, xóa hoạt động, gợi ý chi phí, tìm phương án thay thế và tự động tính toán thời gian, khoảng cách di chuyển. Khi cần, người dùng có thể kích hoạt tác vụ AI chạy nền để sinh trọn vẹn lịch trình từ các địa điểm có thật và dữ liệu thời tiết thực tế với cơ chế kiểm chứng chặt chẽ.

Bên cạnh đó, trợ lý AI hội thoại cho phép người dùng hỏi đáp và nhận các đề xuất điều chỉnh lịch trình có thể xem trước, áp dụng hoặc hoàn tác an toàn theo nguyên tắc con người giữ quyền quyết định. Hệ thống quản lý ngân sách dự toán song song với chi tiêu thực tế, đưa ra cảnh báo kịp thời và tự động gợi ý danh mục chuẩn bị hành lý phù hợp theo thời tiết. Không gian cộng đồng cho phép người dùng khám phá địa điểm, chia sẻ kinh nghiệm, sao chép lịch trình và tạo bài tổng kết chuyến đi bằng AI. Về phía quản trị viên, hệ thống cung cấp công cụ quản lý tài khoản, giám sát chuyến đi toàn hệ thống, thẩm định tập tri thức điểm đến và theo dõi thống kê vận hành tác tử AI.

## 2.2. Yêu cầu của hệ thống TripMind

### 2.2.1. Yêu cầu chức năng

- **Về phía khách:**
  - Đăng ký tài khoản: tạo tài khoản mới với họ tên, email và mật khẩu.
  - Đăng nhập: đăng nhập để trở thành người dùng chính thức và sử dụng các chức năng của hệ thống.
- **Về phía người dùng:**
  - Quản lý tài khoản: cập nhật họ tên, ảnh đại diện, đổi mật khẩu, đăng xuất.
  - Quản lý chuyến đi: tạo mới thủ công hoặc phân tích tự động bằng AI, xem danh sách, xem chi tiết, thay đổi giai đoạn, nhân bản, xóa chuyến đi và xuất lịch trình ra tệp lịch.
  - Quản lý lịch trình: xem lịch trình theo ngày và bản đồ, thêm và xóa hoạt động, nhận gợi ý chi phí, xem và chọn phương án thay thế, xem lý do AI đề xuất hoạt động.
  - Sinh lịch trình tự động bằng AI: yêu cầu sinh lịch trình, theo dõi tiến độ và nhận kết quả đã kiểm chứng.
  - Trò chuyện với trợ lý AI: đặt câu hỏi, xem lịch sử hội thoại, áp dụng, từ chối hoặc hoàn tác đề xuất.
  - Quản lý ngân sách và chi tiêu: xem tổng hợp, nhận cảnh báo, thêm, xem và xóa khoản chi.
  - Quản lý danh sách chuẩn bị: thêm mục, đánh dấu hoàn thành, xóa mục và nhận gợi ý thông minh.
  - Khám phá và đánh giá địa điểm: tìm kiếm, xem bản đồ, lưu địa điểm, đánh giá địa điểm sau chuyến đi.
  - Cộng đồng: xem, lọc, tìm kiếm bài viết, đăng bài, bình luận, bình chọn, sao chép lịch trình, xóa bài của mình, tạo bài tổng kết bằng AI.
- **Về phía quản trị viên:** kế thừa đầy đủ quyền hạn của người dùng
  - Quản lý người dùng: tra cứu danh sách, tạo tài khoản mới, cập nhật vai trò, khóa hoặc mở khóa, đặt lại mật khẩu và xóa tài khoản.
  - Quản lý chuyến đi: xem danh sách, chỉnh sửa thông tin cơ bản và xóa chuyến đi bất kỳ.
  - Quản lý tri thức điểm đến: thêm, sửa, xóa, bật hoặc tắt mục tri thức; trích xuất tri thức từ bài viết cộng đồng.
  - Giám sát AI: xem thống kê số lượt trò chuyện, lượng token tiêu thụ, tỷ lệ lỗi và nhật ký thực thi công cụ.

### 2.2.2. Yêu cầu phi chức năng

- *Giao diện người dùng*
  - Giao diện tiếng Việt, tương thích nhiều kích thước màn hình, có thanh điều hướng thu gọn trên thiết bị di động và hỗ trợ chế độ sáng hoặc tối.
  - Trạng thái đang tải, lỗi và kết quả được thông báo rõ ràng; thao tác nguy hiểm như xóa cần hộp thoại xác nhận.
  - Các tác vụ AI kéo dài phải hiển thị tiến độ hoặc nội dung trả lời dần theo thời gian thực.
- *Bảo mật hệ thống*
  - Xác thực bằng mã thông báo có chữ ký với thời hạn mặc định 24 giờ; mật khẩu băm bằng thuật toán BCrypt; phiên cũ bị vô hiệu khi đổi mật khẩu hoặc khóa tài khoản.
  - Phân quyền theo vai trò người dùng và quản trị viên; người dùng chỉ truy cập được dữ liệu của mình, yêu cầu tới dữ liệu của người khác được phản hồi như không tồn tại để tránh rò rỉ thông tin.
  - Giới hạn tần suất: tối đa 120 yêu cầu mỗi phút cho mỗi người dùng hoặc địa chỉ IP, 20 lượt sử dụng AI mỗi giờ cho mỗi người dùng; tạm khóa đăng nhập sau 5 lần sai mật khẩu trong 5 phút.
  - Giới hạn kích thước nội dung yêu cầu, chỉ chấp nhận các nguồn giao diện được cấu hình, không trả về thông tin riêng tư trong dữ liệu công khai.
- *Độ tin cậy và an toàn dữ liệu của AI*
  - AI không được tự ghi dữ liệu; mọi thay đổi phải qua đề xuất được người dùng duyệt và có thể hoàn tác.
  - Địa điểm do AI sử dụng phải được kiểm chứng là có thật.
  - Khi dịch vụ AI chưa được cấu hình hoặc gặp sự cố, các chức năng còn lại vẫn hoạt động; chức năng phân tích mô tả và tạo bài tổng kết có phương án dự phòng không dùng AI.
- *Hiệu năng và khả năng mở rộng*
  - Tác vụ sinh lịch trình chạy nền qua hàng đợi, có cơ chế khôi phục tác vụ bị gián đoạn.
  - Dữ liệu thời tiết và kết quả tìm kiếm địa điểm được lưu bộ đệm để giảm số lần gọi dịch vụ ngoài.
  - Máy chủ ứng dụng không lưu trạng thái phiên, thuận lợi cho việc mở rộng theo chiều ngang.

## 2.3. Mô hình hóa và mô tả các chức năng

### 2.3.1. Mô hình hóa

#### 2.3.1.1. Mô hình use case tổng quan

Hệ thống có ba tác nhân chính là Khách, Người dùng và Quản trị viên; trong đó Quản trị viên kế thừa toàn bộ chức năng của Người dùng, và Người dùng kế thừa chức năng của Khách. Các dịch vụ bên ngoài gồm Dịch vụ LLM, Google Places và Open-Meteo tham gia với vai trò tác nhân phụ hỗ trợ dữ liệu và xử lý thông minh. Toàn bộ hệ thống được tổ chức thành 6 nhóm use case chính: Xác thực và quản lý tài khoản, Quản lý chuyến đi và lịch trình, Trợ lý AI lập và điều chỉnh lịch trình, Quản lý ngân sách và chuẩn bị hành lý, Khám phá địa điểm và cộng đồng chia sẻ, cùng Quản trị hệ thống.

@fig{DGM-UC-001-tong-quan}{Biểu đồ use case tổng quan}

#### 2.3.1.2. Mô hình use case phía người dùng

@fig{DGM-UC-002-nguoi-dung}{Biểu đồ use case tổng quan phía người dùng}

- Xác thực và quản lý tài khoản: đăng ký tài khoản, đăng nhập, đăng xuất và quản lý thông tin hồ sơ cá nhân.
- Quản lý chuyến đi và lịch trình: tạo chuyến đi qua nhập liệu trực tiếp hoặc phân tích câu mô tả, quản lý danh sách chuyến đi, theo dõi và tùy chỉnh lịch trình chi tiết theo từng ngày trên bản đồ, xuất lịch trình ra tệp lịch.
- Trợ lý AI lập và điều chỉnh lịch trình: yêu cầu AI tự động sinh lịch trình hoàn chỉnh từ địa điểm có thật, hỏi đáp với trợ lý AI, nhận và xử lý các đề xuất thay đổi lịch trình có thể hoàn tác.
- Quản lý ngân sách và chuẩn bị hành lý: theo dõi dự toán và chi tiêu thực tế, quản lý danh sách đồ mang theo và việc cần làm, nhận gợi ý chuẩn bị phù hợp theo thời tiết và chuyến đi.
- Khám phá địa điểm và cộng đồng chia sẻ: tìm kiếm địa điểm, lưu địa điểm yêu thích, đánh giá địa điểm đã đến, chia sẻ bài viết kinh nghiệm và sao chép lịch trình từ cộng đồng.

#### 2.3.1.3. Mô hình use case phía quản trị

@fig{DGM-UC-003-quan-tri}{Biểu đồ use case tổng quan phía quản trị viên}

- Quản lý người dùng: tra cứu danh sách, tạo tài khoản mới, cập nhật vai trò, khóa hoặc mở khóa, đặt lại mật khẩu và xóa tài khoản.
- Quản lý chuyến đi toàn hệ thống: tra cứu, xem chi tiết, chỉnh sửa thông tin cơ bản và xóa chuyến đi bất kỳ.
- Quản lý tri thức điểm đến: thêm, sửa, xóa, bật hoặc tắt các mục tri thức và trích xuất tri thức du lịch từ bài viết cộng đồng bằng AI.
- Giám sát AI: xem thống kê số lượt tương tác, lượng token tiêu thụ, tỷ lệ lỗi và kiểm tra nhật ký thực thi công cụ của trợ lý AI.

### 2.3.2. Mô tả các chức năng

#### 2.3.2.1. Mô tả chức năng "Khám phá địa điểm & Chia sẻ kinh nghiệm"

@usecase[UC01]{Mô tả chức năng "Khám phá địa điểm & Chia sẻ kinh nghiệm"}
name: Khám phá địa điểm & Chia sẻ kinh nghiệm
code: UC_01
actors: Khách vãng lai, Người dùng, Quản trị viên; tác nhân phụ: Google Places
desc: Chức năng cho phép tìm kiếm, khám phá và lưu địa điểm du lịch, đánh giá địa điểm đã đến, xem và tương tác với các bài viết cộng đồng, đồng thời hỗ trợ AI soạn thảo bài viết chia sẻ và sao chép lịch trình sang chuyến đi mới.
trigger: Tác nhân mở màn hình Khám phá địa điểm hoặc Cộng đồng du lịch.
pre: Tìm kiếm và xem bài viết: công khai. Lưu địa điểm, đánh giá, đăng bài và sao chép lịch trình: yêu cầu đăng nhập.
main:
1 | Tác nhân | Nhập từ khóa tìm kiếm hoặc chọn bộ lọc điểm đến.
2 | Hệ thống | Truy vấn dữ liệu địa điểm, lưu bộ đệm kết quả, hiển thị danh sách kèm vị trí trực quan trên bản đồ.
3 | Người dùng | Chọn lưu địa điểm vào danh mục yêu thích, hoặc đánh giá mức độ hài lòng với các địa điểm của chuyến đi đã hoàn thành.
4 | Hệ thống | Ghi nhận trạng thái lưu địa điểm hoặc lưu kết quả đánh giá để tối ưu hóa gợi ý về sau.
5 | Người dùng | Xem bài viết cộng đồng, gửi bình luận, bình chọn bài viết hữu ích hoặc chọn chức năng viết bài chia sẻ kinh nghiệm.
6 | Hệ thống | Với bài viết mới: hỗ trợ AI tự động tổng hợp dữ liệu chuyến đi thành bản nháp hoặc tiếp nhận nội dung người dùng biên soạn.
7 | Người dùng | Xác nhận đăng bài viết lên bảng tin hoặc chọn sao chép lịch trình từ bài viết sang chuyến đi cá nhân mới.
8 | Hệ thống | Xuất bản bài viết lên cộng đồng hoặc khởi tạo chuyến đi mới với các ngày lịch trình được điều chỉnh tương ứng.
alt:
2a | Hệ thống | Dịch vụ tìm kiếm địa điểm ngoài gặp sự cố: tự động chuyển sang tra cứu trên danh mục địa phương nội bộ.
6a | Hệ thống | Dịch vụ AI tổng hợp bài viết gặp lỗi: hiển thị khung soạn thảo chuẩn kèm thông tin chuyến đi thô để người dùng tự chỉnh sửa.
7a | Hệ thống | Định dạng ảnh đính kèm không hợp lệ hoặc vượt kích thước: thông báo từ chối và yêu cầu tải lại.
post: Thông tin địa điểm được tra cứu và lưu trữ; bài viết được xuất bản hoặc chuyến đi mới được sao chép thành công.
@end

@fig{DGM-UC-008-dia-diem-chia-se}{Biểu đồ use case phân rã chức năng "Khám phá địa điểm & Chia sẻ kinh nghiệm"}

#### 2.3.2.2. Mô tả chức năng "Xác thực và quản lý tài khoản"

@usecase[UC02]{Mô tả chức năng "Xác thực và quản lý tài khoản"}
name: Xác thực và quản lý tài khoản
code: UC_02
actors: Khách vãng lai, Người dùng, Quản trị viên
desc: Chức năng cung cấp cơ chế đăng ký tài khoản mới, xác thực đăng nhập, cấp phát và quản lý phiên làm việc JWT, đăng xuất, cập nhật thông tin hồ sơ cá nhân và đổi mật khẩu an toàn.
trigger: Tác nhân thực hiện thao tác đăng ký, đăng nhập, đăng xuất hoặc cập nhật hồ sơ cá nhân.
pre: Đăng ký: email chưa tồn tại. Đăng nhập: tài khoản hợp lệ và đang hoạt động. Cập nhật hồ sơ: đã đăng nhập.
main:
1 | Tác nhân | Nhập thông tin đăng ký gồm họ tên, email, mật khẩu và xác nhận tạo tài khoản; hoặc nhập email, mật khẩu để đăng nhập.
2 | Hệ thống | Kiểm tra cú pháp dữ liệu, chuẩn hóa thông tin và đối chiếu cơ sở dữ liệu.
3 | Hệ thống | Với đăng ký: băm mật khẩu bằng BCrypt, tạo tài khoản mới và gửi thông báo thành công. Với đăng nhập: kiểm tra giới hạn thử sai, đối chiếu mật khẩu và cấp mã phiên JWT.
4 | Người dùng | Đăng nhập thành công, điều hướng vào màn hình làm việc chính của hệ thống.
5 | Người dùng | Truy cập trang hồ sơ cá nhân để cập nhật thông tin hiển thị hoặc nhập mật khẩu cũ cùng mật khẩu mới để thay đổi.
6 | Hệ thống | Kiểm tra tính hợp lệ của dữ liệu mới, lưu thay đổi vào cơ sở dữ liệu, tăng số phiên bản token để hủy các phiên cũ khi đổi mật khẩu.
7 | Người dùng | Nhấn nút đăng xuất khi kết thúc phiên làm việc.
8 | Hệ thống | Hủy phiên làm việc trên giao diện và điều hướng người dùng về màn hình đăng nhập.
alt:
2a | Hệ thống | Email đăng ký đã tồn tại hoặc định dạng dữ liệu không hợp lệ: thông báo lỗi cụ thể cho người dùng.
3a | Hệ thống | Đăng nhập sai mật khẩu quá 5 lần trong 5 phút: tạm khóa chức năng đăng nhập và yêu cầu chờ thời gian quy định.
3b | Hệ thống | Tài khoản đang trong trạng thái bị khóa bởi quản trị viên: từ chối đăng nhập và hiển thị lý do vi phạm.
post: Tài khoản được khởi tạo; phiên đăng nhập được xác lập hoặc kết thúc an toàn; dữ liệu hồ sơ được cập nhật chính xác.
@end

@fig{DGM-UC-004-xac-thuc}{Biểu đồ use case phân rã chức năng "Xác thực và quản lý tài khoản"}

#### 2.3.2.3. Mô tả chức năng "Quản lý chuyến đi và lịch trình"

@usecase[UC03]{Mô tả chức năng "Quản lý chuyến đi và lịch trình"}
name: Quản lý chuyến đi và lịch trình
code: UC_03
actors: Người dùng
desc: Chức năng cho phép người dùng khởi tạo chuyến đi mới qua nhập liệu thủ công hoặc phân tích câu mô tả tự nhiên bằng AI, quản lý danh sách chuyến đi, theo dõi và tùy biến chi tiết các hoạt động lịch trình theo từng ngày, xem phương án thay thế và xuất tệp lịch.
trigger: Người dùng nhấn nút tạo chuyến đi hoặc chọn một chuyến đi trong danh sách.
pre: Người dùng đã đăng nhập thành công vào hệ thống.
main:
1 | Người dùng | Nhập câu mô tả chuyến đi để AI bóc tách thông tin hoặc tự điền biểu mẫu gồm điểm đến, thời gian, ngân sách và sở thích.
2 | Hệ thống | Phân tích thông tin, điền sẵn biểu mẫu và kiểm tra tính hợp lệ của khung thời gian khởi hành.
3 | Người dùng | Xác nhận khởi tạo chuyến đi mới.
4 | Hệ thống | Lưu bản ghi chuyến đi và tự động khởi tạo danh sách các ngày lịch trình tương ứng trong cơ sở dữ liệu.
5 | Người dùng | Mở xem chi tiết chuyến đi, theo dõi dòng thời gian hoạt động và vị trí trực quan trên bản đồ.
6 | Người dùng | Thao tác thêm hoạt động mới, xóa hoạt động, xem gợi ý chi phí hoặc chọn các phương án địa điểm thay thế.
7 | Hệ thống | Cập nhật dữ liệu hoạt động vào ngày tương ứng, tính toán lại chi phí tổng và thời gian di chuyển giữa các điểm.
8 | Người dùng | Thực hiện nhân bản chuyến đi sang mốc thời gian mới hoặc xuất tệp lịch iCalendar về thiết bị.
alt:
2a | Hệ thống | Dịch vụ AI phân tích mô tả gặp sự cố: điều hướng người dùng nhập liệu từng bước theo biểu mẫu chuẩn.
4a | Hệ thống | Ngày kết thúc trước ngày khởi hành hoặc độ dài chuyến đi vượt quá 30 ngày: từ chối tạo và hiển thị thông báo lỗi.
6a | Hệ thống | Khung giờ hoạt động mới bị trùng lặp hoặc xung đột thời gian: hiển thị cảnh báo để người dùng điều chỉnh.
post: Chuyến đi và khung lịch trình được khởi tạo, cập nhật hoặc xuất tệp tin lịch thành công.
@end

@fig{DGM-UC-005-chuyen-di-lich-trinh}{Biểu đồ use case phân rã chức năng "Quản lý chuyến đi và lịch trình"}

#### 2.3.2.4. Mô tả chức năng "Trợ lý AI lập và điều chỉnh lịch trình"

@usecase[UC04]{Mô tả chức năng "Trợ lý AI lập và điều chỉnh lịch trình"}
name: Trợ lý AI lập và điều chỉnh lịch trình
code: UC_04
actors: Người dùng; tác nhân phụ: Dịch vụ LLM, Google Places, Open-Meteo
desc: Chức năng tự động sinh lịch trình hoàn chỉnh từ các địa điểm có thật dựa trên mô hình ngôn ngữ lớn kết hợp dữ liệu thời tiết và tri thức du lịch; hỗ trợ hội thoại trực tiếp với trợ lý AI và tạo các đề xuất điều chỉnh lịch trình có thể hoàn tác an toàn.
trigger: Người dùng chọn chức năng sinh lịch trình AI hoặc gửi tin nhắn trong khung trò chuyện trợ lý.
pre: Người dùng là chủ sở hữu chuyến đi; dịch vụ AI hoạt động bình thường.
main:
1 | Người dùng | Nhấn nút sinh lịch trình tự động hoặc gửi câu hỏi điều chỉnh vào khung chat trợ lý AI.
2 | Hệ thống | Tiếp nhận yêu cầu, kiểm tra hạn mức sử dụng và khởi tạo luồng xử lý tác vụ thông minh.
3 | Hệ thống | Thu thập dữ liệu thực tế gồm địa điểm đã kiểm chứng, dự báo thời tiết từng ngày, tri thức du lịch và loại trừ địa điểm không thích.
4 | Hệ thống | Gửi ngữ cảnh có cấu trúc tới mô hình ngôn ngữ lớn, thực thi vòng lặp gọi công cụ nghiệp vụ để tính toán phương án tối ưu.
5 | Hệ thống | Kiểm chứng nghiêm ngặt kết quả: loại bỏ hoạt động ảo, lập thẻ đề xuất thay đổi lịch trình và truyền dòng dữ liệu về giao diện.
6 | Người dùng | Xem xét thẻ đề xuất thay đổi kèm mức chênh lệch chi phí và lựa chọn áp dụng hoặc từ chối.
7 | Hệ thống | Áp dụng thay đổi vào các ngày lịch trình tương ứng, ghi nhận điểm lưu vết hoàn tác trong cơ sở dữ liệu.
8 | Người dùng | Có thể chọn hoàn tác trong vòng 10 phút để khôi phục lại trạng thái lịch trình trước đó nếu muốn.
alt:
1a | Hệ thống | Lịch trình hiện tại đã có hoạt động: hiển thị hộp thoại cảnh báo và yêu cầu xác nhận ghi đè trước khi tạo mới.
5a | Hệ thống | Mô hình ngôn ngữ trả về kết quả không hợp lệ hoặc mất kết nối: hủy tác vụ và thông báo người dùng gửi lại yêu cầu.
8a | Hệ thống | Quá thời hạn 10 phút hoặc đã phát sinh thay đổi mới: từ chối lệnh hoàn tác và giữ nguyên lịch trình hiện tại.
post: Lịch trình chuyến đi được tự động tạo lập từ địa điểm thực; các đề xuất điều chỉnh qua AI được áp dụng hoặc hoàn tác an toàn.
@end

@fig{DGM-UC-006-tro-ly-ai}{Biểu đồ use case phân rã chức năng "Trợ lý AI lập và điều chỉnh lịch trình"}

#### 2.3.2.5. Mô tả chức năng "Quản lý ngân sách và chuẩn bị hành lý"

@usecase[UC05]{Mô tả chức năng "Quản lý ngân sách và chuẩn bị hành lý"}
name: Quản lý ngân sách và chuẩn bị hành lý
code: UC_05
actors: Người dùng; tác nhân phụ: Open-Meteo
desc: Chức năng hỗ trợ quản lý toàn diện tài chính chuyến đi gồm dự toán, chi phí ước tính, ghi nhận các khoản chi tiêu thực tế, theo dõi hạn mức chi tiêu hàng ngày và quản lý danh mục chuẩn bị đồ dùng, công việc kèm gợi ý thông minh dựa theo thời tiết.
trigger: Người dùng mở thẻ Ngân sách & Chi tiêu hoặc thẻ Danh sách chuẩn bị trong chuyến đi.
pre: Người dùng là chủ sở hữu chuyến đi.
main:
1 | Người dùng | Mở thẻ quản lý ngân sách hoặc danh sách chuẩn bị hành lý trên giao diện chi tiết chuyến đi.
2 | Hệ thống | Tổng hợp và hiển thị trực quan các chỉ số tài chính gồm ngân sách định mức, tổng chi phí dự kiến, số tiền đã chi và định mức chi hàng ngày.
3 | Người dùng | Nhập khoản chi tiêu thực tế gồm số tiền, danh mục chi, thời gian và ghi chú; hoặc thêm đầu việc vào danh sách chuẩn bị.
4 | Hệ thống | Kiểm tra tính hợp lệ của số tiền và loại tiền tệ, lưu bản ghi vào cơ sở dữ liệu và tự động tính toán lại số dư khả dụng.
5 | Người dùng | Nhấn nút gợi ý thông minh trên danh sách chuẩn bị để nhận danh mục khuyến nghị.
6 | Hệ thống | Phân tích điều kiện thời tiết thực tế, thời lượng chuyến đi và đặc điểm đoàn du lịch để sinh danh sách đồ dùng và việc cần làm phù hợp.
7 | Người dùng | Đánh dấu chọn các mục gợi ý mong muốn và xác nhận bổ sung vào danh mục chuẩn bị chính thức.
8 | Người dùng | Đánh dấu hoàn thành các mục đã chuẩn bị xong hoặc xóa các khoản chi tiêu khi có điều chỉnh.
alt:
2a | Hệ thống | Tổng chi tiêu thực tế vượt quá 90% hoặc vượt mức ngân sách thiết lập: hiển thị cảnh báo nổi bật trên giao diện.
4a | Hệ thống | Số tiền chi tiêu nhập vào mang giá trị âm hoặc sai định dạng: từ chối lưu và yêu cầu nhập lại.
6a | Hệ thống | Dịch vụ dự báo thời tiết không khả dụng: áp dụng bộ quy tắc gợi ý mặc định theo thời lượng và mùa du lịch.
post: Các khoản chi tiêu được ghi nhận và tính toán chính xác; danh sách đồ dùng và công việc chuẩn bị được cập nhật đầy đủ.
@end

@fig{DGM-UC-007-ngan-sach-hanh-ly}{Biểu đồ use case phân rã chức năng "Quản lý ngân sách và chuẩn bị hành lý"}

#### 2.3.2.6. Mô tả chức năng "Quản trị hệ thống"

@usecase[UC06]{Mô tả chức năng "Quản trị hệ thống"}
name: Quản trị hệ thống
code: UC_06
actors: Quản trị viên
desc: Chức năng dành cho quản trị viên quản lý tài khoản người dùng, giám sát và kiểm duyệt chuyến đi toàn hệ thống, quản lý cơ sở tri thức điểm đến du lịch gồm thêm, sửa, xóa, trích xuất tự động từ bài viết cộng đồng và theo dõi các chỉ số vận hành của mô hình AI.
trigger: Quản trị viên truy cập khu vực Quản trị hệ thống.
pre: Tài khoản người dùng đã đăng nhập và có vai trò ADMIN.
main:
1 | Quản trị viên | Truy cập bảng điều khiển quản trị, tra cứu danh sách người dùng, chuyến đi hoặc danh mục tri thức điểm đến.
2 | Hệ thống | Xác thực quyền quản trị và hiển thị giao diện quản lý chuyên biệt với đầy đủ công cụ kiểm soát dữ liệu.
3 | Quản trị viên | Thực hiện các thao tác quản lý người dùng: đổi vai trò, khóa tài khoản, đặt lại mật khẩu hoặc xóa tài khoản.
4 | Hệ thống | Cập nhật cơ sở dữ liệu và tự động vô hiệu hóa toàn bộ phiên làm việc của tài khoản bị khóa hoặc đổi mật khẩu.
5 | Quản trị viên | Quản lý kho tri thức điểm đến: tạo mục tri thức mới hoặc chọn trích xuất tri thức từ bài viết cộng đồng chất lượng.
6 | Hệ thống | Với yêu cầu trích xuất: tự động gọi AI tổng hợp thông tin hữu ích từ bài viết thành bản nháp chuẩn hóa để quản trị viên phê duyệt.
7 | Quản trị viên | Chuyển sang khu vực giám sát AI để theo dõi số lượt tương tác, lượng token tiêu thụ, tỷ lệ lỗi và nhật ký gọi công cụ.
8 | Hệ thống | Kết xuất báo cáo thống kê trực quan theo thời gian thực giúp quản trị viên chủ động giám sát chất lượng và chi phí vận hành.
alt:
1a | Hệ thống | Người dùng không có vai trò ADMIN truy cập khu vực quản trị: từ chối truy cập và chuyển hướng về trang chủ.
3a | Hệ thống | Quản trị viên tự khóa hoặc tự xóa tài khoản của chính mình: ngăn chặn thao tác và cảnh báo an toàn.
6a | Hệ thống | Dịch vụ AI trích xuất tri thức gặp lỗi: hiển thị nội dung bài viết thô để quản trị viên tự biên tập thủ công.
post: Dữ liệu người dùng, chuyến đi và tri thức điểm đến được cập nhật an toàn; nhật ký vận hành và giám sát AI được lưu vết đầy đủ.
@end

@fig{DGM-UC-009-quan-tri}{Biểu đồ use case phân rã chức năng "Quản trị hệ thống"}
