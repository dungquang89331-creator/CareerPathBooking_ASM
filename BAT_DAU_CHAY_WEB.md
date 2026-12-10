# CHẠY CAREERPATHBOOKING + SELENIUM (INTELLIJ)

**Chạy toàn bộ tự động hóa:** bấm `RUN_ALL.bat` (xem ASM_README.md). Trong IntelliJ chọn `09 - Web + Selenium All` để chạy toàn bộ 20 ca Selenium; khi web đã mở chọn `08 - Selenium All 20 Cases`.

## Cài đặt một lần
1. Giải nén bản ZIP mới vào thư mục mới. Đóng project cũ trong IntelliJ.
2. Trong SSMS, nếu chưa có DB `CareerPathBooking_ASM_TEST`, chạy `CareerPathBooking_ASM_TEST.sql`. Nếu đã tạo đúng DB và website chạy được thì giữ nguyên.
3. IntelliJ > Open: chọn đúng thư mục `Source_Code/CareerPathBooking` (chứa `pom.xml` và `automation-ui`). Chọn JDK 21. Reload Maven; nếu chưa thấy `careerpath-ui-tests`, chuột phải `automation-ui/pom.xml` > Add as Maven Project. Cần Google Chrome và TestNG plugin.
4. Chỉ khi mật khẩu SQL khác `1234`, sửa `spring.datasource.password=${DB_PASSWORD:1234}` trong `src/main/resources/application.properties` hoặc đặt DB_PASSWORD trong cấu hình `01 - Website CareerPathBooking`. Tài khoản SQL mặc định `sa`, TCP 1433. Website demo: admin / student / consultant, mật khẩu 123456 (DB mới).

## Cách dễ nhất: 1 lần bấm Run
- Dừng website bản cũ nếu đang chạy trên cổng 8081. Chọn `00 - Web + Selenium Login` ở thanh Run trên IntelliJ, bấm Run. Compound khởi động Spring Boot và TestNG song song; TestNG tự đợi website thật sẵn sàng tối đa 90 giây rồi mở Chrome và chạy 6 ca đăng nhập. Không phải tự nhập VM options. Cấu hình `07 - Web + Selenium Smoke` tương tự, chạy 2 ca trong lớp SmokeTest.
- Sau khi TestNG hoàn tất, Spring Boot vẫn chạy. Muốn kiểm thử chức năng khác, chọn riêng `03 - Selenium RegisterUITest`, `04 - Selenium CategoryCRUDTest`, `06 - Selenium AuthorizationTest` hoặc Run trực tiếp class. Không chạy lại compound khi website đang chạy.
- Chạy đủ 20 ca: chuột phải `automation-ui/testng.xml` > Run TestNG. Chạy nhóm smoke 5 ca: `testng-smoke.xml` > Run.

## Cách chạy riêng (đúng cấu trúc Lab)
Run `CareerPathApplication.java` trước; chờ `Started CareerPathApplication`. Mở http://127.0.0.1:8081/home/index kiểm tra, rồi Run `LoginUITest.java`. Nếu không thấy cấu hình compound, cách chạy riêng vẫn sử dụng cùng mã nguồn. Không cần .bat hay CMD. Có thể tạo compound trong Run > Edit Configurations nếu IDE không tự hiện cấu hình dùng chung.

## Khi gặp lỗi
- Chỉ có một địa chỉ mặc định: `http://127.0.0.1:8081`. `localhost:8081` thường cũng truy cập được. `server.address=127.0.0.1` giữ riêng môi trường demo để bảo vệ mật khẩu mẫu; không xóa và không chuyển sang 0.0.0.0.
- Nếu test báo `Website not ready`, xem tab Run của Spring Boot (không phải log Selenium). Port 8081 phải rảnh trước khi khởi động web, DB phải kết nối được. TestNG không mở 6 cửa sổ trắng nữa khi web chưa sẵn sàng.
- Khi mở lại project cũ, VM options hoặc biến PORT cũ có thể ghi đè giá trị mặc định. Dùng thư mục giải nén mới và các cấu hình Run mới.
- `/system/status` phải có `status: UP`, service CareerPath Booking Portal và `uiTestDatabase: true` khi chạy ca ghi dữ liệu. Không dùng DB thường cho ca CRUD/đăng ký.
- CDP warning không đồng nghĩa ChromeDriver lỗi; không đổi thư viện chỉ vì cảnh báo CDP nếu WebDriver vẫn mở Chrome.
- Kết quả: tab TestNG và `automation-ui/target/ui-results.tsv`, `screenshots`. Không ghi PASS nếu test chưa thực thi.

Xem `ASM_README.md` để biết hồ sơ Y1-Y6, 328 test case, JUnit và CI/CD.
