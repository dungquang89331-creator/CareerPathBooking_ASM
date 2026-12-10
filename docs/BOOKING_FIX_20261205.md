> Tài liệu lịch sử của bản gốc. Hướng dẫn triển khai hiện hành: [README.md](../README.md). Không dùng tên SQL cũ.

# CareerPath Booking – bản sửa nghiệp vụ lịch đặt

## Phạm vi
Nguồn: CareerPathBooking(1).rar, thư mục Maven bên trong. Không thay ảnh nền, CSS, JS, fragment layout, cấu hình SQL Server, pom.xml hoặc SQL schema. Không chạy script xóa/khởi tạo database. Không bàn giao target hay .idea. Giữ 6 file Java test cũ; thêm 3 file test với 17 phương thức kiểm thử.

## Lỗi đã xác định qua đọc mã nguồn
- Lọc theo chuyên viên và ngày trước đây sử dụng hai anyMatch riêng, có thể chọn nhầm lịch có hai dòng chi tiết khác nhau. Nay kết hợp trên cùng BookingDetail.
- POST paid trước đây truyền bookingId để redirect nhưng không kiểm tra detail thuộc bookingId. Nay kiểm tra ở AdminService trước khi cập nhật.
- Thiếu log stack trace trong GlobalExceptionHandler; LogInterceptor cũng bỏ qua exception khi render view. Nay ghi lỗi với method, servlet path, handler và exception; không ghi request body, query string, mật khẩu hay token. Log chỉ dùng nội bộ; không công khai log chứa dữ liệu nhạy cảm.
- Không tìm thấy ID trước đây có thể ném NoSuchElementException thành 500. Một số luồng admin đã chuyển sang BusinessException 400; tham số sai kiểu/thiếu được xử lý 400.
- CartService sử dụng LocalTime.plusMinutes có thể quay vòng qua nửa đêm; nay dùng LocalDateTime, kiểm tra thời lượng 15–480 phút theo PackageForm, kết thúc tối đa 19:00, bắt đầu ít nhất 30 phút sau thời điểm hiện tại theo Asia/Ho_Chi_Minh. Mốc đúng 30 phút được cho phép theo thông báo hiện có.
- Tải file đính kèm: kiểm tra đường dẫn thực tế (real path) trong private-attachments, không theo liên kết ra ngoài; thiếu file trả lỗi nghiệp vụ.

## Phòng ngừa lỗi 500 của trang quản lý lịch
- Đặt tên tham số MVC rõ ràng, cung cấp danh sách trạng thái từ controller thay cho inline list ở template, đơn giản hóa các biểu thức nối chuỗi, có xử lý account null ở hai template admin.
- Bổ sung account vào EntityGraph của BookingRepository, tải consultant và consultationPackage ở findByBooking_Id; giữ open-in-view=false.
- Các thay đổi này giảm rủi ro lỗi binding/render/quan hệ, **không chứng minh** nguyên nhân gốc của HTTP 500 cụ thể. Class biên dịch trong RAR có MethodParameters, nên không kết luận thiếu -parameters là nguyên nhân.
- Ảnh màn hình là error/500; lỗi render view có thể đi qua afterCompletion thay vì ControllerAdvice. Chưa có stack trace hoặc database của máy người dùng, chưa xác nhận 500 đã hết.

## Cài đặt
1. Sao lưu project và database hiện tại. Tắt Spring Boot.
2. Bản PATCH: giải nén vào thư mục chứa pom.xml; ghi đè các file src. Bản FULL: giải nén và mở thư mục CareerPathBooking chứa pom.xml bằng IntelliJ.
3. Dùng JDK 21. Giữ cấu hình DB_URL, DB_USER, DB_PASSWORD và SQL Server đang dùng. Không chạy lại database.sql nếu dữ liệu hiện tại đã tồn tại. Tài liệu đính kèm cũ (nếu có) vẫn phải nằm tại private-attachments của thư mục chạy.
4. Terminal Windows: ` .\mvnw.cmd clean test ` rồi ` .\mvnw.cmd spring-boot:run ` hoặc chạy poly.edu.careerpath.CareerPathApplication bằng IntelliJ. Nếu build lỗi, đọc lỗi đầu tiên.
5. Đăng nhập Admin, mở http://localhost:8081/admin/booking/index. Kiểm tra danh sách, lọc, chi tiết, thanh toán và trạng thái. Thử một lịch mới bằng Student và kiểm tra Consultant trên DB kiểm thử riêng.
6. Nếu còn 500, mở Run console, tìm `Unhandled request error:` hoặc `Request/render failure:`, sao chép exception đầu tiên và các dòng `Caused by:` (che thông tin nhạy cảm). Đây là dữ liệu cần để xác định lỗi gốc thay vì đoán. Không đổi sang ddl-auto=create hay bật OSIV để che lỗi.

## Kiểm thử
- JDK 21 compiler parse: 82 file Java, không lỗi cú pháp; không phải biên dịch dependency/type check.
- Đối chiếu byte: tài nguyên static, layout, pom.xml và SQL gốc không đổi.
- Maven Wrapper clean test: thất bại trước khi build do không tải được Maven 3.9.9. Chưa chạy JUnit/MockMvc; chưa xác nhận template render thật, SQL Server, đăng nhập, concurrency, thông báo, toàn bộ regression hoặc lỗi HTTP 500.
- Các test mới: BookingAdminRegressionTest (6), BookingPaymentRegressionTest (6), CartBookingTimeRegressionTest (5). MockMvc test dùng Thymeleaf template thật và repository giả lập, không thay cho integration SQL Server.
- Các test cũ được giữ nguyên; chưa xác minh bộ 114 ASM1 có đầy đủ trong RAR. Các phần không sửa như hệ thống email/Zalo, kiểm thử tải, hủy lịch 24h và quy trình transaction vẫn cần kiểm thử thực tế. Không tạo migration vì chưa có căn cứ thay đổi schema.
