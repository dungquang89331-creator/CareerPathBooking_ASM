# CareerPathBooking Automation Testing

Chạy tất cả 20 ca: `mvnw.cmd -f automation-ui/pom.xml -Dui.suite=testng.xml test` từ project gốc. Smoke 5 ca: `mvnw.cmd -f automation-ui/pom.xml -Dui.suite=testng-smoke.xml test`. IntelliJ: `09 - Web + Selenium All` hoặc `08 - Selenium All 20 Cases` khi web đã chạy. Để chạy JUnit + smoke + full và tổng hợp báo cáo, dùng `RUN_ALL.bat` ở project gốc.

Maven/TestNG project độc lập, JDK 21, Google Chrome. Import `pom.xml` trong IntelliJ. Mặc định `http://127.0.0.1:8081`, Chrome hiển thị. `00 - Web + Selenium Login` khởi động cả website và test; `@BeforeSuite` đợi website thật sẵn sàng. Khi website đã chạy, Run từng class/method hoặc `testng.xml` (20 ca), `testng-smoke.xml` (5 ca). Giữ DB `CareerPathBooking_ASM_TEST` cho ca ghi dữ liệu. Xem `../BAT_DAU_CHAY_WEB.md`.
