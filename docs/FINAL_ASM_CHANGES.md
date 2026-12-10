# Bản FINAL ASM – local-demo

- AccountPasswordService: local-demo + loopback + không có prod mới cho phép đọc/ghi plaintext. BCrypt cũ vẫn xác thực được; production chỉ chấp nhận BCrypt. Không thể giải mã hash cũ.
- SQL: duy nhất CareerPathBooking_FULL.sql; seed 123456, mặc định không ghi đè mật khẩu cũ; tùy chọn @ResetDemoAccounts = 1 yêu cầu xác nhận đúng tài khoản demo, giữ Active của tài khoản có sẵn. Bổ sung EmailVerified và PasswordResetRequests, mở rộng cột mật khẩu cũ nếu ngắn.
- PasswordResetService, LocalOtpSecret: tạo khóa riêng ngẫu nhiên 32 byte ở thư mục user, dùng lại sau restart; production cần khóa được cung cấp. OTP và reset token vẫn băm như cũ.
- EmailService và properties: bỏ thông tin SMTP cá nhân khỏi source, chỉ bật khi đã có thông tin gửi thư. Gmail App Password vẫn cần cấu hình thật.
- AccountPasswordServiceTest, DemoLoginSeedTest, LocalOtpSecretTest: cập nhật và bổ sung ca kiểm thử.
- README, .env.example, docs/PASSWORD_RESET_TESTS.md: cập nhật hướng dẫn. Các tài liệu lịch sử (LOGIN_FIX, AI_IMPLEMENTATION_STATUS, CHANGED_FILES) mô tả phiên bản trước, không dùng làm hướng dẫn cài đặt bản FINAL.

## Kiểm tra thực hiện
- RAR gốc: giải nén 472 tệp, kiểm tra kích thước và CRC.
- JDK 21: javac/java chạy kiểm tra LocalOtpSecret (tạo khóa, tái sử dụng, tính độc lập, quyền POSIX, không ghi đè file hỏng).
- 70 tệp static: CRC khớp với RAR gốc.
- SQL: kiểm tra tĩnh tên bảng/cột trong Entity, seed demo, cờ reset mặc định và một file SQL duy nhất. Chưa thực thi SQL Server.
- Maven clean test và clean package: cả hai không chạy được vì wrapper không tải được Maven 3.9.9; không có kết quả JUnit hoặc build.
- Chưa chạy thử website, giao diện, SMTP Gmail, SQL Server hoặc Windows thực tế. Cần nghiệm thu trên máy người dùng.

## Cảnh báo
Plaintext chỉ dùng cho dữ liệu/mật khẩu giả của ASM; không dùng mật khẩu thật hoặc tái sử dụng. Không mở port ra internet, không dùng SQL seed demo cho production. Nếu đã lộ mật khẩu Gmail, hãy đổi và thu hồi App Password cũ.
