# CareerPath Booking | Bản đầy đủ

**Bản giao diện 09/12/2026.** Xem [cách mở bản mới và kết quả kiểm tra](CAP_NHAT_GIAO_DIEN.md). Nếu đang dùng ASMKY4 FULL, giữ nguyên database và cấu hình kết nối. Các ghi chú bên dưới mô tả cả lần nâng cấp trước.

Mã nguồn đã tích hợp cập nhật ngày 08/12/2026. Giải nén vào một thư mục mới. Nếu đang dùng dự án cũ, giữ bản sao database, cấu hình kết nối và các tệp trong uploads phát sinh trên máy của bạn.

## Chạy trên Windows

1. Mở SQL Server Management Studio. Chọn một trong hai cách sau.
   - Đang dùng database của bản ASMKY4 trước cập nhật. Sao lưu, chọn CareerPathBooking và chạy Upgrade_Student_Consultant.sql.
   - Cài mới. Chạy CareerPathBooking_MERGED.sql để tạo database và dữ liệu demo.
2. Mở thư mục chứa pom.xml trong IntelliJ. Chọn JDK 21, tải lại Maven và chờ tải thư viện.
3. Trong Run → Edit Configurations, chọn CareerPathApplication. Đặt DB_USER và DB_PASSWORD theo tài khoản SQL Server. Nếu máy dùng địa chỉ hoặc cổng khác localhost:1433, đặt thêm DB_URL theo .env.example.
4. Chạy CareerPathApplication và mở http://localhost:8081/home/index. Có thể dùng RUN.bat nếu đã cấu hình JAVA_HOME và biến môi trường phù hợp.
5. Đăng nhập lại, nhấn Ctrl + F5. Nếu thiếu PaymentMethod, kiểm tra database vừa nâng cấp có trùng với database ứng dụng đang kết nối hay không.

## Tài khoản và giao diện

- Tài khoản có username admin được bảo vệ ở giao diện, dịch vụ Java và trigger SQL. Chủ tài khoản vẫn có thể đổi mật khẩu và xác minh email. Quyền quản trị SQL có thể thay đổi trigger. Hãy đổi mật khẩu demo và kiểm tra email khôi phục.
- Chỉ các dòng có Role = STUDENT chuyển sang CUSTOMER. Giữ nguyên username, mật khẩu và trạng thái. Trong ảnh, username student đang là ADMIN và bị khóa. Nếu muốn dùng làm khách, chọn Sửa ở dòng student, chọn CUSTOMER, bật hoạt động nếu cần rồi lưu. Không mở khóa khi chưa xác định đúng chủ tài khoản.
- Dùng Inter cục bộ, giữ nền và ba chủ đề. Menu chính tăng từ 12 lên 15 px. Hồ sơ mở bằng rê chuột, nhấn hoặc bàn phím. Nhấn Esc để đóng. Trên màn hình nhỏ, mở ☰ trước.
- Lịch tôi đã đặt tách khỏi Lịch làm việc. Admin xem toàn bộ lịch trong Quản trị. Chuyên viên có thể đặt miễn phí mọi gói hiện có, kể cả combo. Giá 0 được tính lại phía máy chủ khi lưu. Các đơn cũ giữ giá lịch sử. Dự án hiện quản lý buổi tư vấn, chưa có hệ thống bài giảng riêng.

## Giỏ, ưu đãi và thu tiền

- Khách chưa đăng nhập có thể thêm giỏ rồi đăng nhập để xác nhận. Gói phải hoạt động và có ít nhất một chuyên viên đang hoạt động được liên kết. Nếu thiếu, kiểm tra phân công trong Quản trị. Số buổi tối đa là 15.
- Từ danh sách chọn Thêm vào giỏ hoặc mở Chi tiết rồi chọn combo hai buổi. Trong giỏ chọn chuyên viên, ngày, giờ và bấm Cập nhật lịch riêng cho từng buổi. Không đặt trùng giờ hoặc tự chọn chính mình làm chuyên viên.
- Mức mẫu áp dụng cho tất cả buổi khi giỏ có từ hai buổi hợp lệ, kể cả khác gói. Giảm 10% thông thường, thay bằng 20% từ 19h đến trước 22h mỗi ngày theo giờ Việt Nam. Làm tròn từng buổi đến đồng. Nếu giá thay đổi khi xác nhận, kiểm tra lại trước khi gửi. Có thể chỉnh trong service/Combo.java và cập nhật lời giới thiệu tại templates/consultation/list.html và detail.html.
- VietQR dùng nguyên ảnh cung cấp. Sau khi đặt, người dùng tự nhập số tiền còn lại và nội dung CP kèm mã lịch. Kiểm tra thông tin người nhận trong ứng dụng ngân hàng trước khi chuyển. Quản trị viên đối soát giao dịch rồi đánh dấu từng buổi trong chi tiết lịch. Không có webhook tự động. Ảnh QR là tài nguyên công khai khi triển khai.
- Tiền mặt và thẻ được thu trực tiếp tại quầy. Chưa tích hợp cổng thẻ trực tuyến. Website không yêu cầu số thẻ hay CVV. Chọn phương thức không tự đánh dấu đã thu tiền.
- Trước khi dùng thật, kiểm tra lại tài khoản nhận tiền, giá, giờ sale, thiết bị nhận thẻ và thay cấu hình đăng nhập demo.

## Phạm vi kiểm tra

JDK 21 và Maven. Xem KET_QUA.txt. Chromium dùng H2 ở chế độ tương thích SQL Server với dữ liệu thử. Đã kiểm tra thêm giỏ khi chưa đăng nhập, đặt lịch bằng ba vai trò, hiển thị QR, lựa chọn thẻ tại quầy, menu hồ sơ, mục đang mở và chiều rộng trang chủ 1366/390 px. Đây là kiểm tra mẫu. Chưa thực thi SQL trên SQL Server của người dùng, quét QR bằng ngân hàng, thu tiền thật hoặc chạy toàn bộ 267 trường hợp ASM.

Để quay lại bản cũ, khôi phục đồng bộ mã nguồn và database đã sao lưu. Tránh chạy mã cũ với dữ liệu vai trò mới.
