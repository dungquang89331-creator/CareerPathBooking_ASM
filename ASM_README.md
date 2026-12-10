# ASSIGNMENT – CAREERPATHBOOKING | CHẠY SELENIUM TRỰC TIẾP TRONG INTELLIJ

## Chạy toàn bộ Assignment — cách ưu tiên

1. Giải nén ZIP vào thư mục mới; giữ nguyên thư mục `Test_Documentation` và `Source_Code` trong cùng bộ nộp. SQL Server phải đang hoạt động. Tắt website cũ nếu đang dùng cổng 8081.
2. Vào `Source_Code/CareerPathBooking` và bấm đúp **`RUN_ALL.bat`**. Trình chạy tự tìm JDK 21 (kể cả `.jdks` do IntelliJ tải), chuẩn bị riêng database `CareerPathBooking_ASM_TEST`. Nhập mật khẩu SQL Server khi được hỏi; Enter dùng `1234`. Không xóa database nghiệp vụ.
3. Trình chạy thực hiện RuleChecks Java, toàn bộ JUnit (gồm integration), build website, đợi website sẵn sàng, chạy 5 ca Smoke, sau đó chạy toàn bộ 20 ca Selenium khi smoke đạt. Chrome hiển thị ở chế độ local. Báo cáo từng giai đoạn được lưu dù có lỗi. Nếu JUnit lỗi, tiếp tục kiểm tra UI khi website vẫn có thể build và khởi động. Full UI bị chặn nếu Smoke không đạt.
4. Mở thư mục `test-runs/<ngày-giờ>/`: `phase-status.tsv`, `rulechecks/results.tsv`, `junit/`, `smoke/`, `testng/`, `combined-results.tsv`, `Test_Execution_Report.md` và **`Test_Case_KetQua.xlsx`**. Bộ tổng hợp đối chiếu 328 ID, cập nhật bản sao Excel từ kết quả thực tế, không ghi đè bản mẫu. Smoke chạy lại trong full không tính hai lần; ca chưa chạy vẫn NOT RUN.
5. Với 222 ca Manual/API/SQL, thực hiện các bước trong Test Case, ghi Actual và Evidence vào `manual-results.tsv` của đợt chạy (giữ định dạng TSV, UTF-8). Chỉ ghi PASS/FAIL khi đã thực thi. Bấm `UPDATE_REPORT.bat` và nhập đường dẫn thư mục đợt chạy để cập nhật lại Excel/báo cáo. Ghi lỗi vào Bug Report, retest nếu có lỗi.
6. Khi chỉ cần trình diễn Selenium trong IntelliJ: chọn **`09 - Web + Selenium All`** để chạy website và 20 ca UI; nếu website đã chạy thì chọn **`08 - Selenium All 20 Cases`** hoặc chuột phải `automation-ui/testng.xml` > Run. Cấu hình này không chạy JUnit; dùng RUN_ALL.bat cho toàn bộ tự động hóa. GitHub: push thư mục project gốc có `.github`, mở Actions và lưu các artifact `junit-report`, `testng-ui-report`, `assignment-results`.


## 1. Chuẩn bị website (Y1)

1. Giải nén toàn bộ ZIP; vào `Source_Code/CareerPathBooking`.
2. Mở SQL Server Management Studio (SSMS), kết nối SQL Server. Mở và chạy toàn bộ file **`CareerPathBooking_ASM_TEST.sql`** (Execute/F5). File tạo database thử nghiệm `CareerPathBooking_ASM_TEST`, có dữ liệu mẫu. Không dùng file này trên máy chủ thật. Không cần chạy file MERGED hoặc Upgrade khi cài mới bộ ASM này.
3. Mở thư mục `CareerPathBooking` bằng IntelliJ IDEA, chọn JDK 21. Reload Maven. Website dùng Spring Boot; cấu hình `src/main/resources/application-local-demo.properties` mặc định trỏ đến database ASM_TEST. Trong `src/main/resources/application.properties`, đặt `DB_USER`/`DB_PASSWORD` qua Edit Configurations > Environment variables nếu khác `sa`/`1234`. Nếu SQL dùng host/cổng khác, đặt `DB_URL=jdbc:sqlserver://HOST:PORT;databaseName=CareerPathBooking_ASM_TEST;encrypt=true;trustServerCertificate=true`.
4. Mở `src/main/java/poly/edu/careerpath/CareerPathApplication.java`. Nhấn tam giác xanh cạnh `main()` (hoặc chọn cấu hình `01 - Website CareerPathBooking`). Chờ dòng `Started CareerPathApplication`. Giữ website chạy. Mở `http://127.0.0.1:8081/home/index` để kiểm tra. `/system/status` trả `uiTestDatabase: true` trên DB test.

Tài khoản mẫu khi khởi tạo mới: `admin`, `student`, `consultant`; mật khẩu website: `123456`. Mật khẩu SQL Server là thông tin khác, do bạn đặt. Dùng các tài khoản demo này, không dùng tài khoản thật.

## 2. Chạy Selenium theo mục 5.2–5.6 tài liệu giảng viên (Y4)

**Chạy một nút:** Nếu chưa khởi động website, chọn `00 - Web + Selenium Login` rồi Run. Spring Boot và TestNG khởi động song song, TestNG đợi tối đa 90 giây trước khi mở Chrome. Nếu website đã chạy, chọn cấu hình test riêng. Xem `BAT_DAU_CHAY_WEB.md` trong project. Giữ `server.address=127.0.0.1` để bảo vệ tài khoản demo; không cần chỉnh địa chỉ này.

1. Cài Google Chrome và bật plugin TestNG trong IntelliJ (Settings > Plugins, nếu chưa có). Trong cửa sổ Maven, kiểm tra có cả project `CareerPathBooking` và `careerpath-ui-tests`. Nếu thiếu project thứ hai, mở `automation-ui/pom.xml`, chuột phải > **Add as Maven Project** (hoặc Maven > Link Maven Projects). Reload Maven; chờ tải xong Selenium và TestNG. Nếu dùng một cửa sổ IntelliJ riêng, có thể mở riêng thư mục `automation-ui` như Maven project.
2. Trong Project, mở `automation-ui/src/test/java/poly/edu/careerpath/ui/tests/LoginUITest.java`.
3. Nhấn nút **Run** màu xanh cạnh tên class hoặc cạnh phương thức `customerLogin()`. Chọn Run bằng TestNG. Không cần nhập lệnh, không cần chạy file BAT. Có thể chọn các cấu hình `02 - Selenium LoginUITest`, `03 - Selenium RegisterUITest`, `04 - Selenium CategoryCRUDTest` ở thanh Run sau khi đã import hai Maven projects.
4. Selenium tự mở Chrome có cửa sổ, phóng to, truy cập trang chủ và thực hiện kiểm thử. Khi hoàn tất một test, chụp minh chứng, giữ kết quả khoảng 1,5 giây rồi đóng Chrome. IntelliJ hiện kết quả TestNG Pass/Fail.
5. Mở `RegisterUITest.java`, Run class để kiểm thử đăng ký (4 ca). Mở `CategoryCRUDTest.java`, Run class hoặc `categoryLifecycle()` để nhìn thao tác thêm, đọc, sửa và xóa danh mục (3 ca). Mỗi ca mở trình duyệt mới để không dùng chung phiên.
6. Chạy toàn bộ: chuột phải `automation-ui/testng.xml` > Run. Chạy nhóm smoke: chuột phải `automation-ui/testng-smoke.xml` > Run (5 ca). Nếu Run Configuration bị thiếu module, chọn module Maven `careerpath-ui-tests`; đặt working directory là thư mục `automation-ui`.

Mặc định local: `ui.headless=false`, URL `http://127.0.0.1:8081`, pause 450 ms giữa thao tác. Nếu muốn nhìn chậm hơn, thêm `-Dui.demoDelayMs=1000` ở VM options. Nếu chủ động đổi cổng, phải đổi URL tương ứng trong cấu hình Run hoặc VM options của Selenium. Không cấu hình `--headless` khi trình diễn. Headless chỉ được bật trong GitHub Actions hoặc khi người chạy chọn.

## 3. Cấu trúc Selenium Page Object Model

```text
automation-ui/
├── pom.xml
├── testng.xml
├── testng-smoke.xml
└── src/test/java/poly/edu/careerpath/ui/
    ├── base/BaseTest.java
    ├── pages/
    │   ├── BasePage.java
    │   ├── LoginPage.java
    │   ├── RegisterPage.java
    │   └── CategoryPage.java
    ├── tests/
    │   ├── LoginUITest.java
    │   ├── RegisterUITest.java
    │   ├── CategoryCRUDTest.java
    │   ├── AuthorizationTest.java
    │   └── SmokeTest.java
    ├── utils/
    │   ├── DriverFactory.java
    │   ├── ConfigUtil.java
    │   ├── WebsiteReady.java
    │   ├── TestData.java
    │   ├── ScreenshotUtil.java
    │   └── TestPaths.java
    └── listeners/UiResultListener.java
```

`BaseTest` có `@BeforeSuite` đợi website sẵn sàng, `@BeforeMethod` tạo ChromeDriver với cửa sổ mở lớn và `driver.get()` mở trang web; `@AfterMethod` chụp ảnh và `driver.quit()`. `pages` định nghĩa locator/thao tác HTML thực tế. `tests` chứa TestNG test và assertion. `utils` dùng chung. `listeners` lưu kết quả theo ID. 20 test IDs UI-001 đến UI-020 được giữ nguyên; 5 ca smoke nằm trong nhóm `smoke`. Đăng ký tạo tài khoản `qa_...` riêng trong database test; CRUD tạo ID riêng rồi xóa chính ID đó. UI-014 xác minh danh mục có gói liên quan trước khi thử thao tác xóa. CSRF vẫn hoạt động.

## 4. Báo cáo kiểm thử và CI/CD

- JUnit: Run `src/test/java` hoặc `./mvnw.cmd test` ở thư mục website (Windows CMD: `mvnw.cmd test`).
- TestNG: Run từng class, method hoặc suite XML. Screenshot và `ui-results.tsv` tại `automation-ui/target/` (khi chạy bằng IntelliJ từ root hoặc module). Xem TestNG console để kiểm tra Pass/Fail. Maven xuất `automation-ui/target/surefire-reports/`.
- Lệnh Maven tùy chọn khi website đang chạy: `mvnw.cmd -f automation-ui/pom.xml test`. Smoke: `mvnw.cmd -f automation-ui/pom.xml -Dgroups=smoke test`.
- GitHub Actions sử dụng `.github/workflows/automation-test.yml`, tự chuẩn bị SQL Server ASM_TEST, chạy toàn bộ JUnit (bao gồm integration SQL), nhóm smoke và full Selenium ở headless mode; lưu kết quả riêng theo giai đoạn và upload JUnit, TestNG, báo cáo tổng hợp cùng screenshots.
- `RUN_WEB.bat`, `RUN_SELENIUM.bat`, `RUN_SMOKE.bat` và `RUN_ALL.bat` giữ lại như cách chạy thay thế, không bắt buộc khi Run trong IntelliJ. Mọi cách chạy mặc định đều sử dụng cổng 8081.
- RUN_ALL.bat tự tổng hợp JUnit, Selenium và RuleChecks vào Excel bản sao. `UPDATE_REPORT.bat` cập nhật thêm kết quả thủ công đã có minh chứng. Không đổi kết quả khi chưa chạy.

## 5. Xử lý lỗi thường gặp

| Lỗi | Kiểm tra |
| --- | --- |
| Không thấy nút Run trên class TestNG | Import `automation-ui/pom.xml`, JDK 21, plugin TestNG, Maven Reload; thư mục src/test/java phải là Test Sources Root. |
| Chrome mở nhưng không truy cập web | Website chưa Started, SQL Server lỗi hoặc sai port. Mở `/home/index` bằng Chrome thường trước. |
| Không tạo được ChromeDriver | Chrome đã cài? Selenium Manager cần tải driver ở lần đầu. Nếu máy không tải được, dùng ChromeDriver đúng phiên bản Chrome và đặt biến `CHROMEDRIVER` tới file exe. |
| Báo `uiTestDatabase` không đúng | Chạy đúng SQL ASM_TEST và restart website từ source mới, không chạy nhầm website cũ. Kiểm tra `/system/status`. |
| `Login failed for user sa` | Mật khẩu SQL hoặc SQL authentication/TCP/IP chưa đúng; cấu hình `DB_USER`, `DB_PASSWORD`, `DB_URL`. |
| Port 8081 already in use | Dừng ứng dụng cũ đang dùng cổng 8081; nếu chủ động đổi cổng, cập nhật đồng thời cấu hình web và URL Selenium. |

## 6. Hồ sơ nộp

`Test_Documentation` chứa báo cáo Word, Test Plan, Business Rules, 328 Test Case và Bug Report. `AI_Evidence` lưu các bản mã, prompt, debug, workflow và review. `Minh_Chung` chứa kết quả kiểm thử logic và kiểm tra cấu hình. `GitHub/Repository_Link.txt` điền link repo sau khi push. Nộp theo tên sinh viên – mã môn – Assignment.
