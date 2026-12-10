> Tài liệu lịch sử của bản trước; xem README.md và FINAL_ASM_CHANGES.md cho bản hiện tại.

# Trạng thái kiểm tra bản AI

- Giải nén RAR: thành công, 356 file được giải nén; project gốc được chỉnh sửa trực tiếp.
- SQL: so sánh các script trùng lặp, giữ schema 11 bảng nghiệp vụ, chọn seed BCrypt, hợp nhất 2 chuyên viên bổ sung với 6 phân công demo, thêm AI_Knowledge và 32 mục kiến thức. Kiểm tra bằng đọc mã, chưa thực thi trong SQL Server.
- JavaScript: `node --check src/main/resources/static/js/chatbot.js` không có lỗi.
- Chromium fixture frontend: thành công, bao gồm ba theme, lưu theme, menu mobile, loader, chatbot với API giả lập. Không phải thử nghiệm backend.
- Chromium fixture Galaxy: thành công, 3 theme x 10 viewport, form validation, ảnh nền cục bộ và nút submit. Sửa cách kiểm thử ảnh data URI trong fixture; không thay đổi CSS nền.
- Maven: `./mvnw -q test` dừng ở tải Maven 3.9.9 từ repo.maven.apache.org vì môi trường không phân giải được host. Chưa xác minh compile Java, JUnit, startup, import SQL Server và Gemini thực tế. Không sử dụng API Key đã lộ.
- Thêm 8 test JUnit/Mockito; giữ các test gốc. Chưa chạy.
- Hạn chế: tìm kiếm lexical, chưa semantic/vector; không có OCR, avatar lip-sync, dashboard feedback/statistics, lưu lịch sử dài hạn hoặc cache Gemini. Chưa xác minh đầy đủ URL nguồn ngoài; bản ghi kiến thức là bản tóm tắt biên soạn. Không có truy cập database đang chạy trên máy người dùng. Không thay đổi dữ liệu nghiệp vụ hiện hữu hoặc tự khôi phục mật khẩu plaintext.
- Quyết định: dữ liệu giá/gói/chuyên viên lấy trực tiếp SQL và trình bày bằng code thay vì để Gemini tự suy diễn. Tách hồ sơ đội ngũ giới thiệu và hồ sơ đặt lịch. Không thay đổi CSS/ảnh nền gốc, chỉ cập nhật JS chatbot và thêm mục quản trị AI.
