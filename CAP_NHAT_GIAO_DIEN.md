# CareerPath Booking · Cập nhật giao diện ngày 09/12/2026

## Mở bản mới trên Windows

1. Dừng ứng dụng cũ trong IntelliJ. Giải nén ZIP vào thư mục mới và mở thư mục CareerPathBooking có pom.xml.
2. Chọn JDK 21 cho Project SDK và Maven. Tải lại Maven nếu IntelliJ yêu cầu.
3. Dùng lại cấu hình kết nối SQL Server của bản ASMKY4 FULL đang chạy. Nếu đã thêm ảnh trên máy, sao chép các ảnh còn thiếu từ uploads cũ hoặc dùng lại UPLOAD_DIR.
4. Chạy CareerPathApplication. Mở http://localhost:8081/consultation/list, thêm một gói rồi vào http://localhost:8081/cart/index. Nếu đã đổi cổng, dùng cổng của ứng dụng. Nhấn Ctrl + F5 để tải lại giao diện.
5. Kiểm tra dấu hiệu nhận biết bản mới. Tiêu đề giỏ có hai bước Chọn lịch và Xác nhận khi có gói. Ô chuyên viên nằm trên ngày và giờ. Nút xóa có viền đỏ và biểu tượng thùng rác.

Bản giao diện này giữ nguyên mã Java, cấu hình kết nối và các tệp SQL của ASMKY4 FULL. Nếu bản gốc đang hoạt động, không cần chạy lại SQL. Nếu cài mới hoàn toàn, xem HUONG_DAN.md.

## Thay đổi chính

- Giỏ và trang xác nhận dùng chung lề, khoảng cách và cỡ nút. Khi giỏ có một buổi trên màn hình rộng, hai khung có mép trên và mép dưới ngang nhau.
- Tên và chuyên môn dài có thể xuống dòng trong ô chọn. Trình duyệt hỗ trợ bộ chọn nhiều dòng sẽ hiển thị cả danh sách theo cách này. Trình duyệt cũ dùng danh sách có sẵn của hệ điều hành và hiển thị đầy đủ lựa chọn bằng JavaScript sau khi chọn.
- Các nút cập nhật, xóa, thêm và xác nhận có viền, bóng nhẹ và trạng thái khi di chuột, nhấn hoặc dùng bàn phím. Khi thiếu chỗ, ngày, giờ và các nút tự xếp thành hàng riêng.
- Trên trang đặt lịch, thanh nhạc và nút hỗ trợ chuyển xuống dưới biểu mẫu khi lề không đủ rộng. Khi mở, bảng điều khiển vẫn nổi. Ba chủ đề và ảnh nền Quy Nhơn được giữ lại.
- Thanh điều hướng, nút trong biểu mẫu, bộ lọc gói, một số ô chọn quản trị và bảng rộng cũng được căn lại. Bảng nhiều cột có thể cuộn ngang trong khung.
- Vẫn cần bấm Cập nhật lịch riêng cho từng buổi trước khi sửa buổi khác hoặc sang xác nhận. Dòng nhắc xuất hiện khi có thay đổi chưa lưu. Trang xác nhận hiển thị tên chuyên viên nếu còn trong danh sách và ngày theo định dạng ngày/tháng/năm. Ô nhập ngày trên giỏ theo thiết lập trình duyệt.

## Kiểm tra bản này

- Maven và JDK 21 ghi nhận 160 kiểm thử đạt, 12 kiểm thử tích hợp có điều kiện được bỏ qua. Không có kiểm thử Java thất bại.
- Chromium chạy đạt 5 bài trong src/test/browser/booking-layout.spec.js. Ba bài kiểm tra bố cục lần lượt dùng ba chủ đề, mỗi chủ đề ở 16 chiều rộng từ 320 đến 1920 px. Hai bài còn lại kiểm tra cách hiển thị dự phòng và đường dẫn từ giỏ trống.
- Trên Spring Boot với dữ liệu thử H2 ở chế độ tương thích SQL Server, đã kiểm tra thêm hai buổi, cập nhật độc lập, xóa từng buổi, hủy hoặc đồng ý xóa cả giỏ, đăng nhập, xác nhận đặt lịch và mở chi tiết. Đã kiểm tra chiều rộng một số trang công khai, tài khoản và quản trị.
- Chưa chạy trực tiếp với SQL Server của người dùng hoặc trên thiết bị iOS và Android thật. H2 chỉ dùng trong môi trường kiểm thử tạm thời. Dự án bàn giao vẫn dùng SQL Server.

## Chạy lại kiểm tra bố cục nếu cần

Chạy ứng dụng với dữ liệu có ít nhất một gói được phân công chuyên viên. Trong thư mục dự án, dùng Node.js và chạy lần lượt các lệnh sau.

```powershell
npm ci
npx playwright install chromium
npm run test:booking-ui
```

Nếu gói đầu tiên chưa có chuyên viên, đặt biến môi trường CP_PACKAGE_ID bằng mã gói phù hợp. CP_TEST_URL cho phép đổi địa chỉ mặc định http://localhost:8081. Bộ kiểm tra giao diện dùng phiên khách riêng và chỉ thao tác trên giỏ thử.
