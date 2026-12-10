> Tài liệu lịch sử của bản trước; xem README.md và FINAL_ASM_CHANGES.md cho bản hiện tại.

> Tài liệu lịch sử của bản gốc. Hướng dẫn triển khai hiện hành: [README.md](../README.md). Không dùng tên SQL cũ.

# Danh sách thay đổi theo byte so với ZIP gốc

## Sửa đổi
- .env.example
- .mvn/wrapper/maven-wrapper.properties
- README.md
- database.sql
- pom.xml
- src/main/java/poly/edu/careerpath/config/GlobalModel.java
- src/main/java/poly/edu/careerpath/config/WebConfig.java
- src/main/java/poly/edu/careerpath/interceptor/AuthInterceptor.java
- src/main/java/vn/fpt/polytechnic/asmnhom/AsmnhomApplication.java
- src/main/resources/application.properties
- src/main/resources/static/js/chatbot.js
- src/main/resources/static/js/theme-manager.js
- src/main/resources/templates/account/forgot.html
- src/main/resources/templates/account/password.html
- src/main/resources/templates/account/profile.html
- src/main/resources/templates/account/reset.html
- src/main/resources/templates/admin/account-form.html
- src/main/resources/templates/admin/accounts.html
- src/main/resources/templates/admin/booking-detail.html
- src/main/resources/templates/admin/bookings.html
- src/main/resources/templates/admin/categories.html
- src/main/resources/templates/admin/category-form.html
- src/main/resources/templates/admin/consultant-form.html
- src/main/resources/templates/admin/consultants.html
- src/main/resources/templates/admin/dashboard.html
- src/main/resources/templates/admin/notifications.html
- src/main/resources/templates/admin/offerings.html
- src/main/resources/templates/admin/package-form.html
- src/main/resources/templates/admin/packages.html
- src/main/resources/templates/admin/reports.html
- src/main/resources/templates/auth/login.html
- src/main/resources/templates/auth/signup.html
- src/main/resources/templates/booking/checkout.html
- src/main/resources/templates/booking/detail.html
- src/main/resources/templates/booking/list.html
- src/main/resources/templates/booking/my-packages.html
- src/main/resources/templates/cart/index.html
- src/main/resources/templates/consultant/schedule.html
- src/main/resources/templates/consultation/detail.html
- src/main/resources/templates/consultation/list.html
- src/main/resources/templates/error/404.html
- src/main/resources/templates/error/500.html
- src/main/resources/templates/error/business.html
- src/main/resources/templates/error/denied.html
- src/main/resources/templates/fragments/layout.html
- src/main/resources/templates/home/about.html
- src/main/resources/templates/home/contact.html
- src/main/resources/templates/home/help.html
- src/main/resources/templates/home/index.html
- src/test/java/vn/fpt/polytechnic/asmnhom/AsmnhomApplicationTests.java

## Thêm mới
- RUN.bat
- database/database.sql
- database/database_secure_bcrypt_original.sql
- database/update_demo_passwords.sql
- docs/FRONTEND_TEST_OUTPUT.txt
- docs/MAVEN_ATTEMPT.txt
- docs/PORTABILITY_REPORT.md
- src/main/java/poly/edu/careerpath/controller/AssistantController.java
- src/main/resources/static/js/interaction-effects.js
- src/main/resources/static/js/loader.js
- src/main/resources/static/vendor/bootstrap/LICENSE.txt
- src/main/resources/static/vendor/bootstrap/bootstrap.min.css
- tools/frontend_smoke.py

## Bỏ khỏi ZIP
- .idea/ và target/ (cấu hình cá nhân và build cũ; mã nguồn giữ nguyên)
