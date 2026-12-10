> Tài liệu lịch sử của bản gốc. Hướng dẫn triển khai hiện hành: [README.md](../README.md). Không dùng tên SQL cũ.

# Checklist kiểm thử (cần thực hiện trên máy có Maven và SQL Server)

| STT | Thao tác và kết quả mong đợi | Kết quả | Bằng chứng |
|---|---|---|---|
| 1 | Execute `database.sql`, tạo đủ bảng và dữ liệu mẫu | CHƯA CHẠY | |
| 2 | `mvn clean test` thành công | CHƯA CHẠY | |
| 3 | Spring Boot bắt đầu trên port 8081, `/system/status` trả UP | CHƯA CHẠY | |
| 4 | Trang chủ render featured từ SQL Server; ảnh/JS/CSS tải được | CHƯA CHẠY | |
| 5 | Tìm kiếm, category, min/max price, sort, pagination 6 mục/trang | CHƯA CHẠY | |
| 6 | DataBinding checkout bị lỗi giữ dữ liệu và hiện th:errors | CHƯA CHẠY | |
| 7 | Đăng ký trùng username/email bị chặn | CHƯA CHẠY | |
| 8 | local-demo: mật khẩu plaintext Student/Consultant/Admin; prod: BCrypt; inactive bị từ chối | CHƯA CHẠY | |
| 9 | Guest thêm giỏ, chuyển trang, sau login vẫn còn giỏ | CHƯA CHẠY | |
| 10 | Cart cập nhật chuyên viên/ngày/giờ; tổng tiền đúng | CHƯA CHẠY | |
| 11 | Checkout tạo Booking + BookingDetail + BookingContact | CHƯA CHẠY | |
| 12 | Giờ trùng cùng consultant và lịch trùng của student bị từ chối | CHƯA CHẠY | |
| 13 | Hai request checkout đồng thời không tạo lịch chồng | CHƯA CHẠY | |
| 14 | Hủy trước 24h được, dưới 24h bị chặn | CHƯA CHẠY | |
| 15 | Student không xem được lịch người khác | CHƯA CHẠY | |
| 16 | Consultant chỉ xem lịch chuyên viên được liên kết | CHƯA CHẠY | |
| 17 | Truy cập `/admin/**` bởi Guest/Student/Consultant bị chặn | CHƯA CHẠY | |
| 18 | POST không có CSRF token bị chặn 403 | CHƯA CHẠY | |
| 19 | Admin CRUD danh mục/gói/chuyên viên/tài khoản | CHƯA CHẠY | |
| 20 | Upload chỉ nhận định dạng ảnh cho gói, tệp booking được bảo vệ | CHƯA CHẠY | |
| 21 | Admin phân công Consultant ↔ Package, khóa tài khoản | CHƯA CHẠY | |
| 22 | Report COUNT/SUM/AVG/MAX/MIN từ DB; không tính CANCELLED | CHƯA CHẠY | |
| 23 | Giao diện VI/EN có chuyển Message Source | CHƯA CHẠY | |
| 24 | SMTP bật và email có gửi tới hộp thư thử được cho phép | CHƯA CHẠY | |
| 25 | Zalo OA với template được duyệt: API phản hồi, nhật ký SENT | CHƯA CHẠY | |
| 26 | Scheduled Task nhắc lịch ngày mai không gửi lặp lại | CHƯA CHẠY | |
| 27 | Responsive mobile/menu/animation/table scroll | CHƯA CHẠY | |
| 28 | 404/403/500 và các trường hợp lỗi DB | CHƯA CHẠY | |

**Hướng dẫn:** Thay CHƯA CHẠY bằng PASS hoặc FAIL *sau khi thực sự thử*. Đính ảnh/log, ghi ngày và cách tái hiện lỗi. Không tự bịa kết quả.
