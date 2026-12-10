# FINAL_POLISHED – 07/12/2026

- Nguồn: CareerPathBooking_ASMKY4.zip do người dùng tải lên (không thay bằng bản khác).
- `CareerPathBooking_FULL.sql`: bỏ seed CROSS JOIN gán 4 chuyên viên cho tất cả 12 gói. Cài mới dùng 21 liên kết mẫu theo chuyên môn của 6 chuyên viên, bao phủ cả 12 gói. Nâng cấp chỉ loại bỏ các liên kết mẫu không phù hợp nếu nhận diện đầy đủ 48 liên kết cũ và đúng 4 hồ sơ/12 gói; không xóa lịch đặt hoặc tài khoản. `@RepairLegacyDemoAssignments=0` để giữ toàn bộ phân công cũ. Phân công đã được tùy chỉnh cần Admin rà soát. Đây là phân công đề xuất dựa trên chuyên môn seed, không phải chứng chỉ thực tế.
- `CatalogService`, `CartService`, `consultation/detail.html`, `cart/index.html`: lấy chuyên viên theo quan hệ, gói và chuyên viên active, loại trùng ID, sắp tên; không cho thêm gói chưa có chuyên viên; không hiện nút đặt lịch với ADMIN/CONSULTANT, interceptor cũ giữ nguyên.
- `final-polish.css`, `fragments/layout.html`: màu chữ theo theme, thẻ chuyên viên dễ đọc, kích thước chữ và ngắt dòng; sticky footer và khoảng đệm nằm bên trong footer để tránh player/chatbot che copyright khi cuộn tới cuối.
- `GlobalModel`, `home/contact.html`, `application.properties`: ẩn địa chỉ liên hệ mẫu hoặc chưa cấu hình. Không tự đặt địa chỉ mới.
- Thêm `CatalogAssignmentRegressionTest` (5 ca) và `ContactConfigTest` (4 ca), giữ nguyên các test cũ. Cơ chế login/OTP, tài nguyên ảnh/font/nhạc/JS cũ không thay đổi.

## Kiểm tra đã thực hiện
- Chromium kiểm tra fixture HTML tĩnh dựa trên CSS thật, 3 theme x 8 viewport, Footer ngắn/dài, bật/tắt chatbot. Tương phản tối thiểu tính trên nền tối nhất: default 7.35:1, elegant 7.16:1, premium 5.01:1. Không phải kiểm thử HTML render bởi Spring. Player mô phỏng dạng thu gọn, chưa kiểm tra âm thanh thực tế. Không xác nhận toàn bộ website/ảnh nền trên fixture.
- Kiểm tra tĩnh 12 gói/21 phân công, tên bảng/cột xuất hiện trong SQL, UTF-8 và glyph tiếng Việt của 6 trọng lượng font; JS syntax; kiểm tra không đổi byte tài nguyên tĩnh gốc. Java comparator kiểm tra độc lập bằng JDK 21.
- Maven `clean test`, `clean package`: đã thử nhưng wrapper không tải được Maven 3.9.9. Chưa chạy JUnit mới/cũ, chưa biên dịch toàn bộ project. Không có SQL Server/SMTP để chạy migration, OTP hoặc kiểm thử tích hợp; chưa xác nhận ảnh Unsplash ngoài mạng, nghiệp vụ tất cả trang/role, 220 ca hồi quy hay zoom trình duyệt. Các ảnh gói giữ nguyên URL nguồn và fallback cũ.

## Trên máy người nhận
Sao lưu DB; dừng app; chạy toàn bộ FULL.sql trong SSMS, xem Messages; kiểm tra Quản trị → phân công gói; mở project bằng JDK 21, cấu hình DB/SMTP đã có và chạy `mvnw.cmd clean test`, `mvnw.cmd clean package`. Kiểm tra riêng `/consultation/detail/12`, cả 12 gói, cả 3 theme và các role. Đăng nhập bằng mật khẩu đang dùng; `@ResetDemoAccounts` mặc định 0.


## Student & Consultant update (10/12/2026)

Xem BUG_FIX_REPORT.md. Danh sách tệp thay đổi so với RAR gốc:

- MODIFIED `CareerPathBooking_MERGED.sql`
- MODIFIED `HUONG_DAN.md`
- MODIFIED `README.md`
- MODIFIED `src/main/java/poly/edu/careerpath/config/GlobalModel.java`
- MODIFIED `src/main/java/poly/edu/careerpath/controller/AuthController.java`
- MODIFIED `src/main/java/poly/edu/careerpath/controller/BookingController.java`
- MODIFIED `src/main/java/poly/edu/careerpath/controller/CartController.java`
- MODIFIED `src/main/java/poly/edu/careerpath/controller/ConsultantController.java`
- MODIFIED `src/main/java/poly/edu/careerpath/controller/ConsultationController.java`
- MODIFIED `src/main/java/poly/edu/careerpath/entity/Account.java`
- MODIFIED `src/main/java/poly/edu/careerpath/repository/BookingDetailRepository.java`
- MODIFIED `src/main/java/poly/edu/careerpath/repository/ConsultationPackageRepository.java`
- MODIFIED `src/main/java/poly/edu/careerpath/service/AuthService.java`
- MODIFIED `src/main/java/poly/edu/careerpath/service/BookingService.java`
- MODIFIED `src/main/java/poly/edu/careerpath/service/CartService.java`
- MODIFIED `src/main/java/poly/edu/careerpath/service/CatalogService.java`
- MODIFIED `src/main/java/poly/edu/careerpath/util/CredentialStamp.java`
- MODIFIED `src/main/resources/messages.properties`
- MODIFIED `src/main/resources/messages_en.properties`
- MODIFIED `src/main/resources/messages_vi.properties`
- MODIFIED `src/main/resources/static/css/controls.css`
- MODIFIED `src/main/resources/templates/booking/detail.html`
- MODIFIED `src/main/resources/templates/cart/index.html`
- MODIFIED `src/main/resources/templates/consultant/schedule.html`
- MODIFIED `src/main/resources/templates/consultation/detail.html`
- MODIFIED `src/main/resources/templates/consultation/list.html`
- MODIFIED `src/main/resources/templates/fragments/layout.html`
- MODIFIED `src/main/resources/templates/home/contact.html`
- MODIFIED `src/test/java/poly/edu/careerpath/DemoLoginSeedTest.java`
- MODIFIED `src/test/java/poly/edu/careerpath/service/PortalUpgradeTest.java`
- NEW `Upgrade_Student_Consultant.sql`
- NEW `src/main/java/poly/edu/careerpath/config/SessionMutexConfig.java`
- NEW `src/main/java/poly/edu/careerpath/entity/ConsultantAccountAction.java`
- NEW `src/main/java/poly/edu/careerpath/repository/ConsultantAccountActionRepository.java`
- NEW `src/main/java/poly/edu/careerpath/service/ConsultantStudentService.java`
- NEW `src/main/resources/templates/consultant/student-detail.html`
- NEW `src/main/resources/templates/consultant/students.html`
- NEW `src/main/resources/templates/consultation/offers.html`
- NEW `src/test/java/poly/edu/careerpath/service/ConsultantStudentServiceTest.java`
