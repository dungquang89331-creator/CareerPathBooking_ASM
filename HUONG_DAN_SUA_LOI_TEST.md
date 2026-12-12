# Bản sửa kiểm thử CareerPathBooking – 12/12/2026

## Phạm vi
- Bản gốc: NguyenQuangDung_Assignment_Full_Execution_8081(3).zip.
- Sửa source chạy thật trong `Source_Code/CareerPathBooking`, không thay đổi báo cáo Word/Excel, SQL tạo database hay ảnh minh chứng đã có. Không truy cập GitHub, không push, không sửa database của bạn.
- Kết quả TSV có trong ZIP trước sửa: 16 PASS, 4 FAIL (UI-006, UI-009, UI-012, UI-017). Ảnh cũ bao gồm cả ảnh các lần chạy khác; không phải kết quả mới. Ảnh và TSV cũ được chuyển sang `Minh_Chung/Truoc_Sua_Loi_20261212/automation-ui` để không lẫn với kết quả chạy mới. Các file build trong target được bỏ để buộc biên dịch lại.

## Đã thay đổi
1. BasePage/LoginPage/RegisterPage/CategoryPage: dùng thao tác bàn phím thật cho các nút form, liên kết và menu; chờ DOM mới sau POST, kể cả khi URL không đổi. Kiểm tra giá trị input và báo trường không hợp lệ. Không bỏ qua CSRF hoặc validation ngoài các ca âm đã được thiết kế kiểm tra validation phía server.
2. UI-006: username/email mới mỗi lần chạy. Sau khi xác nhận đăng ký thành công, dùng một trình duyệt admin riêng để xóa đúng tài khoản CUSTOMER có username và email test khớp, kiểm tra đã xóa. Không xóa tài khoản không xác định được quyền sở hữu. Nếu lỗi trước khi xác nhận tạo xong, log ID để kiểm tra thủ công.
3. UI-007: giữ nguyên ca kiểm tra trùng tài khoản student; xác minh đúng thông báo trùng username. UI-009: xác minh đúng thông báo mật khẩu xác nhận không khớp.
4. UI-012: ID ngẫu nhiên tối đa 20 ký tự; xác minh ID chưa có, kiểm thử Create/Read/Update/Delete, giữ dữ liệu seed ACADEMIC. Dọn đúng danh mục có ID/tên do ca tạo, kiểm tra đã xóa. Lỗi dọn dữ liệu không được tính thành PASS.
5. UI-017: chỉ mở menu khi đóng, kích hoạt nút Logout bằng phím Enter; giữ nguyên LoginUITest.java và assertion truy cập hồ sơ sau khi logout.
6. Tách ảnh/TSV cũ khi chạy TestNG trực tiếp bằng IntelliJ. Log loại lỗi/vị trí lỗi trong TSV. Không thay đổi số lượng 20 UI, 5 smoke và ma trận JUnit.
7. automation-test.yml: password SA ngẫu nhiên riêng từng lần chạy, SQL Server Docker mới mỗi job, dọn container/volume, hiển thị trạng thái từng giai đoạn, giữ gate FAIL và tất cả artifacts. CollectResults.java được giữ nguyên bản đã sửa mapping trong ZIP.
8. maven.yml: JDK 21, build-only với -DskipTests để không chạy JUnit thiếu SQL Server ở workflow phụ. Kiểm thử đầy đủ vẫn bắt buộc trong automation-test.yml. Bỏ bước gửi dependency graph tùy chọn trong workflow phụ.
9. `scripts/Preview-Old-QA-Data.sql`: truy vấn chỉ đọc để tìm tài khoản/danh mục QA từ bản cũ. Không tự xóa hàng nào. Dùng giao diện Admin để xóa từng mục test đã kiểm tra, không xóa student/admin/consultant hoặc danh mục seed.

## Cách chạy
1. Giải nén vào thư mục mới, mở `Source_Code/CareerPathBooking` bằng IntelliJ. JDK 21, reload Maven cả project chính và automation-ui.
2. Dừng website cũ nếu đang chạy. Trong SSMS chạy toàn bộ `CareerPathBooking_ASM_TEST.sql` nếu cần tạo/nâng cấp database test. Script giữ dữ liệu hiện có; KHÔNG DROP database. Không chạy SQL test trên database nghiệp vụ. Nếu muốn kiểm tra dữ liệu còn sót, chạy riêng `scripts/Preview-Old-QA-Data.sql`; kiểm tra từng hàng rồi xử lý bằng giao diện Admin nếu cần.
3. Chạy website với profile local-demo, cổng 8081, DB_URL trỏ CareerPathBooking_ASM_TEST, DB_USER/DB_PASSWORD đúng máy bạn. Hoặc dùng RUN_SELENIUM.bat để chạy có script chuẩn bị DB/website; RUN_SELENIUM_EXISTING.bat khi website test đã sẵn sàng. Không chạy nhiều bộ test đồng thời trên cùng DB; nếu chạy đi chạy lại quá nhanh, giới hạn đăng nhập thật của ứng dụng có thể cần chờ hết cửa sổ một phút. Không tắt rate limiter.
4. Trong IntelliJ chọn `08 - Selenium All 20 Cases`, hoặc PowerShell ở thư mục project:
   ```powershell
   .\mvnw.cmd -B -ntp -f automation-ui/pom.xml '-Dui.suite=testng.xml' '-Dui.baseUrl=http://127.0.0.1:8081' '-Dui.headless=false' '-Dui.allowWrites=true' clean test
   ```
5. Đọc `automation-ui/target/ui-results.tsv`, `automation-ui/target/surefire-reports` và `automation-ui/target/screenshots`. Khi chạy qua script, báo cáo từng đợt nằm trong `test-runs/`. Ảnh cũ không phải kết quả chạy mới.
6. Chỉ khi tự muốn cập nhật GitHub, chép những file trong gói bản vá vào project hiện tại (đường dẫn tương đối từ gốc CareerPathBooking), kiểm tra diff, rồi tự commit/push. Không cần chép đè .git hoặc toàn bộ project đang làm việc.

## Xác minh đã thực hiện trên bản sửa
- Chạy Java 21 trực tiếp: 68/68 standalone assertions, không có lỗi.
- Kiểm tra 100.000 ID sinh từ TestData: đúng định dạng, dài 20, không trùng trong mẫu.
- Kiểm tra TestPaths: chuyển ảnh/TSV cũ sang previous-runs, không để lại file kết quả cũ ở vị trí kết quả mới.
- Biên dịch trực tiếp CollectResults.java, TestData.java, TestPaths.java và ConfigUtil.java bằng javac 21.
- Đọc YAML, kiểm tra cú pháp các đoạn Bash của hai workflow.
- Chromium DOM mô phỏng (dùng JS menu và validation thật trong source, không kết nối Spring/SQL): kiểm tra submit qua Enter, logout menu đóng/đã hover mở, hủy/xác nhận xóa tại 1440x1000, 1280x720, 1024x650; đều đạt. Token CSRF mô phỏng được giữ nguyên trong form.
- Chưa chạy bộ Selenium/TestNG 20 ca và JUnit 360 ca tích hợp trên bản sửa: môi trường không có SQL Server/Docker và Maven Wrapper không tải được Maven/phụ thuộc. Không khẳng định CI xanh cho bản sửa trước khi bạn thực thi thực tế. Không chỉnh kết quả PASS/FAIL đã ghi trong báo cáo cũ.
