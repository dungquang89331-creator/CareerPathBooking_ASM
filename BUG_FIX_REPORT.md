# Báo cáo sửa lỗi – CareerPath Student & Consultant

**Trạng thái: đã sửa mã nguồn theo phạm vi bên dưới; chưa nghiệm thu toàn website.** Bản gốc là CareerPathBooking_ASMKY4_UI_FULL.rar, giải nén trực tiếp, không thay bằng project khác.

| Hạng mục | Đã chỉnh sửa | Xác minh |
|---|---|---|
| Footer | Liên hệ trỏ `/home/contact`; giữ cấu hình liên hệ gốc | Chưa chạy browser |
| Flash Sale | Banner đỏ cam khi 19–22h; route `/consultation/offers` lấy gói active có chuyên viên active từ SQL; ngoài khung chỉ hiển thị combo thường | Java Combo độc lập đạt, truy vấn chưa chạy |
| Chi tiết gói | Nút quay lại theo nguồn danh sách/ưu đãi, giữ tham số bộ lọc; thông tin giữ theo entity hiện có | Chưa render |
| Cart | Kiểm tra duplicate trong mutex session; trạng thái đã có trong giỏ; combo hai buổi được thêm một lần, từng buổi có line ID | JUnit chưa chạy |
| Checkout | Chặn CUSTOMER đăng ký thêm gói đang có lịch NEW/CONFIRMED, vẫn cho gói khác và đăng ký lại sau DONE/CANCELLED; không thay đổi giá gốc | JUnit/SQL chưa chạy |
| Ngôn ngữ | Thêm message keys cho menu/footer, list/detail, cart, contact, dashboard và màn quản lý sinh viên; giữ locale khi logout | Kiểm tra key đã đạt, còn nhiều nhãn/validation/nội dung DB chưa dịch |
| Consultant | Thống kê theo BookingDetail được giao, hôm nay/tuần/tháng, NEW/CONFIRMED/DONE/CANCELLED, tỷ lệ DONE / tổng buổi; lọc ngày/trạng thái | Chưa chạy Spring |
| Quản lý sinh viên | Danh sách, lọc tên/email/gói/trạng thái, trang chi tiết và lịch thuộc phân công; không cấp quyền xem toàn bộ dữ liệu | Thêm 6 JUnit, chưa chạy |
| Vô hiệu hóa | Chỉ CUSTOMER thuộc riêng chuyên viên, không có lịch đang hoạt động hoặc đã ghi nhận thanh toán, lý do bắt buộc, xác nhận, khóa account, tăng SessionVersion, audit trong transaction | JUnit/SQL chưa chạy |
| SQL | File MERGED giữ nguyên phần gốc và thêm migration; file Upgrade_Student_Consultant.sql cho database cũ | Chưa thực thi SSMS |
| Cài đặt | Sửa tên SQL trong README/HUONG_DAN/test seed; không đóng gói target/IDE cache | Kiểm tra file |

## Quyết định và giới hạn
- Flash Sale của source gốc là giảm giá theo **combo từ 2 buổi**: 10% thường, 20% trong 19h–22h Việt Nam. Không có dữ liệu chương trình ưu đãi riêng từng khóa, không tự tạo giá sale cho một buổi.
- Website chưa có LMS/quyền học riêng. Trang chẩn đoán chỉ hiển thị trạng thái account, email, booking, paid và hướng dẫn khôi phục qua chức năng quên mật khẩu hoặc Admin; chưa có chức năng tự động khôi phục quyền học. Không xóa vĩnh viễn tài khoản hoặc tạo lại tự động. Admin có thể kích hoạt lại qua chức năng quản trị sẵn có. Giữ cơ chế khách chưa đăng nhập có thể chuẩn bị giỏ, phải đăng nhập khi checkout.
- Thêm `SessionVersion` để phiên cũ không hoạt động lại sau khi vô hiệu hóa. Sau triển khai cần đăng nhập lại. Bắt buộc chạy migration trước khi app khởi động vì ddl-auto=validate.
- Không chuyển mã role; giữ CUSTOMER. Giữ asset, ba theme và chatbot; chưa kiểm tra visual hoặc hồi quy các tính năng cũ. Bản dịch chỉ là phần đã sửa, dữ liệu tên/mô tả DB giữ nguyên; chưa đạt yêu cầu 100% i18n. Không tạo screenshot giả.
- Không xác minh mật khẩu demo, quyền Admin, các luồng thanh toán, toàn bộ test cũ hoặc hiệu năng. Kiểm tra source và các phép thử riêng không tương đương build/website hoạt động.

## Kiểm tra thực tế
PASS slot adjacency
PASS slot overlap
PASS password min
PASS password valid
PASS password byte limit
PASS email normalize
PASS combo before sale
PASS sale starts
PASS sale ends
PASS combo price
Total 10 standalone checks; not application/JUnit/browser results.

Node syntax checks: 12/12 top-level JS files passed.
POM XML well-formed.
Repair message keys: 133; same set in all 3 bundles, all literal repair keys used in templates present.
No Spring/Thymeleaf rendering or SQL Server execution performed.

Maven Wrapper: không tải được Maven 3.9.9 (xem MAVEN_ENVIRONMENT.log). Không có compile Spring Boot, JUnit, SQL Server, Selenium hoặc Playwright mới. Tất cả các test ứng dụng chưa chạy ghi BLOCKED/NOT RUN, không ghi PASS.

## Các bước nghiệm thu
1. Sao lưu DB. Chạy SQL migration đúng hướng dẫn.
2. `java -version`, `mvnw.cmd -v`, `mvnw.cmd clean test`, `mvnw.cmd clean package`, `mvnw.cmd spring-boot:run`.
3. Dùng hai sinh viên và hai chuyên viên trên DB thử nghiệm. Kiểm tra giỏ trùng/khác, combo, đặt lịch, đăng ký lại; kiểm tra sale trước 19h, trong 19–22h, sau 22h.
4. Chuyên viên A/B không được xem dữ liệu của nhau. Gửi URL/POST ngoài phạm vi với CSRF hợp lệ. Thử vô hiệu hóa account không có thanh toán/lịch hoạt động, có thanh toán, nhiều chuyên viên, admin, và kiểm tra nhật ký.
5. Kiểm tra cả 3 theme, hai ngôn ngữ, desktop/mobile; bổ sung các ảnh và kết quả thật.
