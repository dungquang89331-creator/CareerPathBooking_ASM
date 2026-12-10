> Tài liệu lịch sử của bản trước; xem README.md và FINAL_ASM_CHANGES.md cho bản hiện tại.

# LOGIN_FIXED — ghi nhận bản vá

## Nguyên nhân xác minh từ mã nguồn
- SQL gốc seed BCrypt cost 12 cho `Demo@123`, không phải `123456`. Hash gốc được kiểm tra bằng libcrypt BCrypt. AuthService gọi AccountPasswordService.matches; form gửi username/password đúng và bảng Accounts phù hợp với Entity trong SQL gốc.
- SQL FULL chỉ seed tài khoản khi database mới (#CPFresh=1). Database cũ không tự cập nhật password. Trạng thái DB của người dùng chưa được truy cập, vì vậy không kết luận đã xác minh nguyên nhân runtime duy nhất.

## Thay đổi
- CareerPathBooking_FULL.sql: ba hash độc lập cost 12 khớp 123456, chỉ dành cho local-demo.
- FIX_LOGIN_ACCOUNTS.sql: reset rõ ràng, kiểm tra danh tính demo, thêm tài khoản thiếu, mở rộng cột password kiểu text nếu ngắn, kiểm tra consultant liên kết, transaction rollback nếu lỗi; không xóa dữ liệu nghiệp vụ.
- AccountPasswordService.java: kiểm tra định dạng BCrypt chặt hơn; không cho hash hỏng đi vào đường so sánh plaintext legacy. Cơ chế mặc định BCrypt vẫn giữ nguyên.
- DemoLoginSeedTest.java: kiểm tra hash trong hai SQL với BeanConfig BCryptPasswordEncoder thực tế.
- DemoLoginSqlIntegrationTest.java: kiểm tra SQL Server qua MockMvc, đăng nhập ba role, email, sai/rỗng mật khẩu và phân quyền.
- soundscape.spec.js: cập nhật mật khẩu test demo. README.md: cách cài mới, nâng cấp, phân biệt mật khẩu SQL và website. Xóa target build cũ khỏi gói bàn giao.

## Bằng chứng và giới hạn
- Đã xác minh toàn bộ 3 hash mới nhận 123456, từ chối mật khẩu khác bằng libcrypt BCrypt; seed và script fix chứa cùng hash theo từng tài khoản.
- Đã đối chiếu luồng Controller/DTO/Service/Repository/Entity và schema Accounts bằng đọc mã nguồn. Không thay đổi UI, CSS, JS ứng dụng, ảnh, âm thanh.
- JDK 21 có sẵn. Đã thử `./mvnw clean test` và `./mvnw clean package`; cả hai dừng trước build do không tải được Maven 3.9.9 từ repo.maven.apache.org (DNS/network). Chưa chạy test Java, chưa build JAR, chưa chạy SQL Server hoặc website, chưa kiểm thử 30 tình huống yêu cầu đầy đủ. Không tuyên bố các kiểm thử này thành công.

## Nghiệm thu trên máy local
1. Backup database. Cài mới chạy FULL. Nâng cấp chạy FULL rồi FIX trong SSMS trên database demo. Nếu identity guard dừng, kiểm tra email/role và consultant mapping trước khi sửa; không tắt guard tùy tiện.
2. Chọn JDK 21, nhập đúng DB_URL/DB_USER/DB_PASSWORD, profile local-demo. Chạy `mvnw.cmd clean test` và `mvnw.cmd clean package`.
3. Trên SQL Server kiểm thử với dữ liệu demo, chạy PowerShell `$env:RUN_SQL_INTEGRATION_TEST='true'; .\mvnw.cmd -Dtest=DemoLoginSqlIntegrationTest test`. Với email demo cũ đã được điều chỉnh theo thực tế, cập nhật email kỳ vọng ở test tương ứng.
4. `mvnw.cmd clean spring-boot:run`. Thử admin/student/consultant với 123456, email, password sai, logout, session, role, ba theme; chạy script FIX lần nữa và kiểm tra không tăng số tài khoản hoặc mất dữ liệu. Kiểm thử đăng ký, đổi/quên mật khẩu với mật khẩu mạnh theo quy tắc hiện có. Không sử dụng password demo trên production.
