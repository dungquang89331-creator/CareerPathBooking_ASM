> **Chạy ASM:** Xem [BAT_DAU_CHAY_WEB.md](BAT_DAU_CHAY_WEB.md). Mặc định cổng 8081. Chọn `00 - Web + Selenium Login` trong IntelliJ để khởi động cả hai tiến trình.

> **Bản Assignment Selenium:** chạy `CareerPathBooking_ASM_TEST.sql`, mở `CareerPathApplication.java` và Run, sau đó Run TestNG tại `automation-ui`. Local-demo mặc định sử dụng database `CareerPathBooking_ASM_TEST`. Xem `ASM_README.md` để thực hiện đúng hướng dẫn.

# CareerPath Booking Portal – Student & Consultant update (10/12/2026)

**Đã sửa mã nguồn, chưa build/kiểm thử toàn ứng dụng do Maven không tải được.**

- Cài mới: chạy toàn bộ `CareerPathBooking_MERGED.sql` trong SSMS (SQL Server).
- Database đúng phiên bản ASMKY4 UI FULL đã hoạt động: sao lưu, chạy `Upgrade_Student_Consultant.sql` trước khi mở bản mới. Nếu còn thiếu schema gốc, chạy file MERGED theo hướng dẫn và kiểm tra thông báo SQL.
- Không chạy cả hai file nếu đã chạy MERGED thành công. Migration thêm bảng nhật ký và cột `SessionVersion`, không xóa dữ liệu. Các phiên đăng nhập cũ sẽ phải đăng nhập lại do thay đổi cách tính dấu xác thực.
- Mở thư mục chứa `pom.xml`, chọn JDK 21, đặt `DB_URL`, `DB_USER`, `DB_PASSWORD` theo SQL Server đang dùng; dừng bản cũ trước khi chạy `mvnw.cmd clean test` và `mvnw.cmd spring-boot:run`.
- Xem `BUG_FIX_REPORT.md` và `TEST_RESULTS/` để biết kết quả thực tế, không dùng nhật ký bản cũ để chứng minh bản này.
- Website là hệ thống đặt lịch tư vấn, không có LMS hoàn chỉnh; chức năng kiểm tra quyền truy cập là màn hình chẩn đoán, không tự cấp quyền học hoặc sửa trạng thái thanh toán. Admin mở lại tài khoản bị vô hiệu hóa bằng chức năng quản lý hiện có.

---
Tài liệu gốc (đã đồng bộ tên SQL):

**Bản giao diện 09/12/2026.** Xem [cách mở bản mới và kết quả kiểm tra](CAP_NHAT_GIAO_DIEN.md). Nếu đang dùng ASMKY4 FULL, giữ nguyên database và cấu hình kết nối. Các ghi chú bên dưới mô tả cả lần nâng cấp trước.

# CareerPath Booking AI V4 · Galaxy Soundscape

Java 21, Spring Boot 3.5, Thymeleaf và SQL Server. V4 tích hợp CareerPath Soundscape vào mã nguồn V3, với ba bộ nhạc dành cho các giao diện Mặc định, Thanh lịch và Cao cấp.

## Cài đặt

1. Giải nén ZIP và mở thư mục có `pom.xml` trong IntelliJ IDEA. Chọn **JDK 21** cho project, Maven Importer và Run Configuration.
2. Cài SQL Server 2017 trở lên, bật TCP/IP và tạo thông tin đăng nhập cho ứng dụng. Mở **`CareerPathBooking_MERGED.sql`** trong SSMS dưới mã hóa UTF-8 rồi chạy toàn bộ. Cần quyền tạo database nếu chưa có `CareerPathBooking`. Sao lưu database trước khi nâng cấp bản đang sử dụng.
3. Tạo Spring Boot Run Configuration cho `poly.edu.careerpath.CareerPathApplication`. Đặt `DB_URL`, `DB_USER` và `DB_PASSWORD` theo `.env.example`. Spring Boot đọc biến môi trường của tiến trình. Tệp mẫu dùng để đối chiếu tên biến.
4. Chạy từ IntelliJ hoặc dùng `./mvnw spring-boot:run` trên Linux/macOS và `mvnw.cmd spring-boot:run` trên Windows. Mở <http://localhost:8081>. Lần đầu Maven cần tải các dependency.
5. Database mới có tài khoản demo `admin`, `student` và `consultant` với mật khẩu demo `123456` (plaintext, chỉ local-demo). Database đã dùng giữ tài khoản và mật khẩu hiện có; nếu muốn đồng bộ ba tài khoản demo, sao lưu rồi đổi `@ResetDemoAccounts` từ 0 thành 1 trong file FULL và chạy toàn bộ trong SSMS. Nếu script báo email/role khác, kiểm tra đúng danh tính demo trước khi chỉnh email dự kiến trong script. Profile mặc định `local-demo` lắng nghe ở loopback. Khi triển khai, dùng `SPRING_PROFILES_ACTIVE=prod`, HTTPS, tài khoản SQL riêng và mật khẩu khác cho tài khoản demo.

Script SQL tạo cấu trúc, dữ liệu demo cho cài đặt mới và bổ sung cột thời lượng, chỉ mục và chủ đề kiến thức còn thiếu cho bản V2. Thời lượng lịch mới được lưu tại thời điểm đặt. Lịch cũ chưa lưu thời lượng vẫn hiển thị theo dữ liệu gói hiện có. Dữ liệu lịch hẹn và tệp đính kèm đã phát sinh trên máy cũ cần được sao lưu riêng trước khi chuyển máy.

## Bản FINAL_POLISHED – nâng cấp phân công và giao diện

- Chạy lại **một file `CareerPathBooking_MERGED.sql`** trên database đã sao lưu. Script sửa phân công mẫu 4 chuyên viên × 12 gói nếu nhận diện đầy đủ dữ liệu cũ, không đổi tên chuyên viên, giá, mật khẩu hoặc lịch đã đặt. Nếu phân công đã được Admin chỉnh, script giữ nguyên; vào Quản trị để rà soát lại. Nếu muốn giữ cả mẫu gán tràn, đặt `@RepairLegacyDemoAssignments = 0` trước khi chạy. Các chuyên môn là dữ liệu demo, Admin có thể sửa phân công theo thực tế.
- Sửa tương phản tên chuyên viên và footer trong 3 theme; giỏ chỉ cho thêm gói có chuyên viên hoạt động. Admin và Consultant không có nút thêm vào giỏ tại trang chi tiết.
- Cấu hình `CONTACT_EMAIL`, `CONTACT_FACEBOOK`, `CONTACT_ZALO`, `CONTACT_MAP`, `CONTACT_MAP_EMBED` với thông tin chính thức. Mục chưa cấu hình được ẩn; không hiển thị địa chỉ mẫu.
- Kết quả kiểm tra của bản này và các giới hạn xem `CHANGELOG.md`. Kết quả lịch sử của các bản cũ không phải kết quả kiểm thử bản này.

## Khắc phục đăng nhập (bản LOGIN_FIXED)

- Website: `admin / 123456`, `student / 123456`, `consultant / 123456` (chỉ local-demo). Mật khẩu `DB_PASSWORD` là mật khẩu SQL Server thật, độc lập với mật khẩu website.
- Database mới: chạy toàn bộ `CareerPathBooking_MERGED.sql`. Database cũ: chạy file FULL để bổ sung schema. Chỉ bật `@ResetDemoAccounts = 1` trong file FULL nếu muốn đặt lại ba tài khoản demo; đưa về 0 sau khi chạy. Không cần xóa database. Script kiểm tra role/email, có transaction và không đặt lại tài khoản khác. Nếu gặp lỗi 51002, 51003 hoặc 51006, đọc thông báo và xác minh dữ liệu trước khi sửa, không bỏ qua chốt bảo vệ.
- Local-demo chỉ chạy loopback và cho phép mật khẩu mẫu plaintext; tài khoản cũ dùng BCrypt vẫn xác thực được. Production bắt buộc BCrypt, không dùng tài khoản hoặc mật khẩu thật trong local-demo. Không tự động thay đổi mật khẩu hiện có.
- Trong IntelliJ kiểm tra profile `local-demo`, biến `DB_URL`, `DB_USER`, `DB_PASSWORD` và chọn đúng module chứa `pom.xml`. Dừng phiên chạy cũ rồi `mvnw.cmd clean spring-boot:run`; truy cập `/auth/login`. Chạy `SELECT DB_NAME()` bằng đúng kết nối mà ứng dụng dùng để đối chiếu.
- Bản vá hiện được kiểm tra hash bằng thư viện BCrypt độc lập; test Java và SQL Server cần chạy trên máy có Maven/dependency/SQL Server. Xem `docs/LOGIN_FIX.md` để phân biệt kết quả đã xác minh và bước chưa thực hiện.

## Gemini, email và Zalo

- Có thể chạy ngay bằng tra cứu dữ liệu SQL và Keyword RAG. Muốn bật Gemini, đặt `GEMINI_API_KEY` từ dự án Free Tier của bạn. Model mặc định là `gemini-3.1-flash-lite`. Giới hạn cục bộ mặc định là 5 lượt/phút và 50 lượt/24 giờ trên mỗi tiến trình. Xem điều kiện Free Tier theo dự án và khu vực trong bảng giá Google. [Google AI Studio](https://aistudio.google.com/apikey) · [Bảng giá Gemini](https://ai.google.dev/gemini-api/docs/pricing#gemini-3.1-flash-lite)
- Câu hỏi về gói, giá, giờ tư vấn và chuyên viên dùng dữ liệu công khai hiện hành. Câu hỏi học tập dùng các đoạn kiến thức phù hợp. Tài liệu do quản trị viên tải lên chỉ dùng để tra cứu trong ứng dụng. Dữ liệu riêng tư hoặc bí mật cần nằm ngoài kho kiến thức công khai. Chat ghi nhớ câu hỏi liên quan gần nhất trong phiên. Lịch sử hiển thị nằm trong tab hiện tại.
- Trong **Quản trị → Kho kiến thức AI**, có thể thêm, sửa, vô hiệu hóa và nhập tài liệu PDF, DOCX, XLSX, CSV, TXT tối đa 5 MB. TXT/CSV dùng UTF-8. PDF cần có văn bản có thể trích xuất. Bảng giá, kết nối Gemini và tài liệu có thể được kiểm tra độc lập tại màn hình này.
- Để gửi email hoặc Zalo, cấu hình các biến SMTP/Zalo trong `.env.example`. Luồng khôi phục OTP không cần URL công khai. Triển khai nhiều tiến trình cần kiểm tra cấu hình điều phối gửi thông báo. Với proxy, cấu hình địa chỉ khách tin cậy để giới hạn đăng nhập áp dụng đúng địa chỉ.

## Thay đổi chính

- Đóng gói Be Vietnam Pro cùng giấy phép OFL, chuẩn hóa UTF-8 và sửa bố cục bảng quản trị hẹp. Ảnh gói từ Unsplash cần Internet và có ảnh dự phòng cục bộ.
- Kiểm tra lại giỏ, giá và khung giờ khi xác nhận. Hai yêu cầu trùng giờ dùng chung khóa SQL. Đặt lịch lưu thời lượng tại thời điểm xác nhận. Hủy và cập nhật thanh toán kiểm tra trạng thái dưới khóa giao dịch.
- Gemini trả về chế độ dự phòng khi thiếu cấu hình, hết lượt, timeout, lỗi HTTP hoặc dữ liệu trả về không hợp lệ. Bổ sung ca kiểm thử tiếng Việt có dấu, không dấu, hỏi nối tiếp, giá biên, phân biệt đội ngũ và bảo vệ thông tin riêng tư.
- Giới hạn thử đăng nhập trên từng tiến trình, giữ mã phiên trong cookie, dùng OTP và quyền đặt lại ngắn hạn trong phiên, giới hạn thời gian chờ SMTP/Zalo và bảo vệ tài liệu đính kèm khi giao dịch đặt lịch bị hủy bỏ.

## Kiểm thử

`./mvnw clean test` và `./mvnw clean package` chạy bộ kiểm thử mặc định. Trên **SQL Server kiểm thử vừa nạp dữ liệu demo**, đặt thêm `RUN_SQL_INTEGRATION_TEST=true` để chạy khởi động Spring, Hibernate schema validation và 100 tình huống chatbot trong `src/test/resources/assistant-cases.tsv`. Hai bài kiểm tra hội thoại bổ sung xác minh hỏi nối tiếp và đổi chủ đề.

Các ca Gemini dùng máy chủ HTTP mô phỏng. Gửi email, Zalo, Gemini với khóa thật và quyền free tier của tài khoản người nhận cần kiểm tra trên cấu hình thực tế. Bộ 114 ca ASM1 gốc không có trong nguồn được cung cấp.

Theo README gốc, bản V3 được build và chạy bằng JDK 21 với SQL Server 2022. Tệp SQL đã được chạy trên database mới và chạy lại. Kết quả giữ 12 gói, 6 chuyên viên và 38 mục kiến thức khởi tạo. Kiểm thử Chromium bao phủ các trang công khai và theo vai trò, ba theme, khung nhìn từ 320 đến 1920 px, đặt lịch đồng thời, hủy lịch, tệp đính kèm và tra cứu AI dự phòng. Kiểm thử Edge, Firefox, microphone thực tế và gửi thông báo qua nhà cung cấp chưa được thực hiện.

## CareerPath Soundscape · V4

Mở trình phát ở góc dưới bên trái và nhấn **Phát nhạc**. Ba giao diện chọn Future Pulse, Dreamscape và Golden Horizon. Trình phát đầy đủ cho phép chọn bộ nhạc, tua, chỉnh âm lượng, tắt tiếng, lặp, phát ngẫu nhiên và chọn kiểu sóng âm. Trong **Cài đặt âm nhạc**, có thể tắt đồng bộ theme, bật chế độ tập trung hoặc hẹn giờ 15, 30 hay 60 phút. Chế độ tập trung chọn bản phối nhẹ của bộ nhạc, giới hạn âm lượng, lặp bài hiện tại và dừng visualizer. Khi sử dụng micro, nhạc tạm dừng. Khi trợ lý đọc, nhạc giảm âm lượng hoặc tạm dừng tùy cài đặt.

Âm lượng mặc định là 15%. Các trang Spring MVC lưu bài, vị trí gần nhất và cài đặt trong trình duyệt. Sau khi tải lại hoặc chuyển trang, nhấn Phát để tiếp tục. Những trình duyệt hỗ trợ BroadcastChannel tạm dừng nhạc ở tab trước khi người dùng phát nhạc ở tab khác. Các trình duyệt hỗ trợ Web Audio có crossfade 1,5 giây và visualizer dùng dữ liệu âm thanh. Thiết lập giảm chuyển động của thiết bị tắt visualizer. Khi Web Audio không khả dụng, trình phát dùng audio gốc của trình duyệt. Mức điều chỉnh âm lượng trong chế độ này phụ thuộc thiết bị.

Chín MP3 và ảnh bìa có sẵn trong project. Tính năng âm nhạc hoạt động với tài nguyên local và dùng chung file `CareerPathBooking_MERGED.sql` đã có. Xem [MUSIC_CREDITS.md](MUSIC_CREDITS.md) để biết nguồn và quyền sử dụng. Chỉ khi cần kết xuất lại audio, dùng Python 3 với NumPy, SciPy và FFmpeg có `libmp3lame`, sau đó chạy `python tools/generate_soundscape.py`.

### Kiểm thử Soundscape

- Chạy `./mvnw clean test` và `./mvnw clean package` trên JDK 21. Trên Windows dùng `mvnw.cmd`.
- Khởi động ứng dụng với SQL Server demo trên môi trường kiểm thử. Dùng Node.js 20 trở lên. Chạy `npm ci`, `npx playwright install chromium`, rồi `npm run test:music`. Có thể đặt `CP_TEST_URL` để chọn URL gốc (mặc định `http://localhost:8081`), hoặc `CP_CHROMIUM` để dùng Chromium đã cài. Kiểm thử đăng nhập sử dụng tài khoản demo trong SQL. Kiểm thử giọng nói mô phỏng trạng thái của Web Speech API để kiểm tra phối hợp với nhạc nhất quán giữa các lần chạy.

## Khôi phục mật khẩu qua email (OTP)

1. Sao lưu database. Database cũ và mới đều chạy toàn bộ `CareerPathBooking_MERGED.sql` trong SSMS; mặc định không đặt lại mật khẩu hiện có.
2. Cấu hình Gmail gửi thư một lần: bật xác minh hai bước cho tài khoản gửi; nếu tài khoản cho phép, tạo App Password tại https://myaccount.google.com/apppasswords. Không nhập mật khẩu Gmail thông thường.
3. Trong IntelliJ → Run → Edit Configurations → Environment variables, giữ DB_URL/DB_USER/DB_PASSWORD hiện có và thêm:

```text
MAIL_ENABLED=true
MAIL_FROM=your-mail@gmail.com
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=your-mail@gmail.com
SMTP_PASSWORD=YOUR_APP_PASSWORD
```

Local-demo tự tạo khóa OTP ngẫu nhiên trong thư mục người dùng `~/.careerpathbooking/otp.key` nếu chưa có biến RECOVERY_OTP_KEY. Giữ file này riêng tư và không sao chép vào project. Production bắt buộc khai báo khóa riêng (ít nhất 32 byte UTF-8) và dùng BCrypt. `.env.example` chỉ là mẫu, Spring Boot không tự đọc `.env`. Khởi động lại một lần sau khi cấu hình SMTP.

4. Đăng nhập với tài khoản đang dùng được → Thông tin cá nhân → nhập email thật, mật khẩu hiện tại nếu thay đổi email → Lưu → Gửi mã xác minh → nhập OTP. Các tài khoản demo có email `.demo` giả, không nhận được thư. Email cũ chưa được xác minh không được tự động đánh dấu tin cậy. Nếu đã mất mật khẩu trước khi xác minh email, cần quản trị viên xác minh danh tính qua quy trình hỗ trợ riêng.
5. Đăng xuất → Quên mật khẩu → email đã xác minh → nhập OTP → nhập mật khẩu mới → đăng nhập. Mật khẩu cũ và các phiên đăng nhập cũ không còn hợp lệ; không cần sửa Java, chạy UPDATE hoặc restart ứng dụng cho từng lần đặt lại.

- OTP 6 chữ số, 5 phút, tối đa 5 lần nhập sai, 60 giây giữa hai lần gửi, 5 yêu cầu/tài khoản/giờ. Giới hạn IP theo tiến trình; triển khai nhiều máy cần giới hạn phân tán. SMTP gửi bất đồng bộ sau commit, không trả trạng thái tài khoản ra ngoài; lỗi gửi được log theo loại lỗi (không có OTP). Khi không nhận được thư, xem thư rác và log quản trị rồi yêu cầu lại. Không đảm bảo giao thư nếu nhà cung cấp từ chối hoặc hàng đợi đầy.
- Token đặt lại chỉ nằm trong phiên phía máy chủ và lưu hash trong SQL; hết hạn sau 5 phút kể từ lúc xác minh. Các mã/link của luồng cũ không còn được chấp nhận.
- Bản này chưa được chạy Maven/SQL Server/SMTP thực tế trong môi trường đóng gói. Xem `docs/PASSWORD_RESET_TESTS.md` để nghiệm thu trên máy của bạn.

## Mật khẩu ASM local-demo
Chỉ dùng tài khoản/mật khẩu giả, không dùng lại mật khẩu thật. Profile local-demo mặc định lưu mật khẩu thường và chỉ lắng nghe loopback; các hash BCrypt cũ vẫn đăng nhập được nếu nhớ mật khẩu, lần đổi mật khẩu tiếp theo lưu theo chế độ local. Không thể giải mã hash cũ. Production luôn từ chối plaintext kể cả khi có biến cấu hình bật demo; cần database riêng và quy trình cấp lại mật khẩu BCrypt trước triển khai. Không sử dụng SQL seed demo trên production. Mật khẩu mới tối thiểu 8 ký tự; `123456` là ngoại lệ dành cho seed demo.
