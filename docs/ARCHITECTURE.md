> Tài liệu lịch sử của bản gốc. Hướng dẫn triển khai hiện hành: [README.md](../README.md). Không dùng tên SQL cũ.

# Kiến trúc & sơ đồ chức năng – CareerPath

## 1. Kiến trúc

```
Browser (HTML/CSS/JS)
  ├─ GET /consultation/list → ConsultationController → CatalogService → JpaRepository → SQL Server
  ├─ POST /cart/add/{id} → CartController → CartService → HttpSession[CART]
  ├─ POST /booking/checkout → BookingController → BookingService (@Transactional)
  │                       ├─ lock Consultant (PESSIMISTIC_WRITE)
  │                       ├─ validate slot overlap
  │                       ├─ Booking + BookingDetail + BookingContact
  │                       └─ NotificationOutbox (PENDING)
  ├─ /consultant/schedule → ConsultantController → ConsultantAccounts → booking assignment
  └─ /admin/** → AuthInterceptor (role ADMIN) → Admin controllers/services → Repository

Background Scheduler → NotificationOutbox → SMTP / Zalo OA API
                           └─ SKIPPED if provider not configured
```

## 2. Quan hệ SQL Server

```
ConsultationCategories (1) ── (N) ConsultationPackages
Consultants           (N) ── (N) ConsultationPackages  through ConsultantPackages
Accounts              (1) ── (N) Bookings
Bookings              (1) ── (N) BookingDetails
BookingDetails        (N) ── (1) ConsultationPackages
BookingDetails        (N) ── (1) Consultants
Accounts              (1) ── (0..1) ConsultantAccounts ── (1) Consultants
Bookings              (1) ── (0..1) BookingContacts
Bookings              (1) ── (N) NotificationOutbox
Accounts              (1) ── (N) PasswordResetTokens
```

## 3. Phân quyền

| URL | Guest | Student | Consultant | Admin |
|---|---:|---:|---:|---:|
| /home/**, /consultation/** | ✅ | ✅ | ✅ | ✅ |
| /cart/** | ✅ | ✅ | ❌ | ❌ |
| /auth/login, /account/sign-up, /account/forgot-password | ✅ | ✅ | ✅ | ✅ |
| /booking/checkout, /booking/cancel | ❌ | ✅ | ❌ | ❌ |
| /booking/list, /booking/detail | ❌ | ✅ (own) | ✅ (assigned) | ✅ (all) |
| /consultant/schedule | ❌ | ❌ | ✅ | ✅ |
| /account/profile | ❌ | ✅ | ✅ | ✅ |
| /admin/** | ❌ | ❌ | ❌ | ✅ |

Toàn bộ POST yêu cầu token CSRF hợp lệ; phép xác minh role/đăng nhập được đặt tập trung trong interceptor và quyền sở hữu theo record ở service/controller.

## 4. Các ràng buộc thời gian

- Cho phép đặt lịch từ ngày hiện tại, cần trước ít nhất 30 phút nếu chọn trong ngày.
- Mỗi package có thời lượng 15–480 phút; danh sách `TIME_SLOTS` trong `CartService`.
- Không được đặt trùng khoảng [start,end) của một consultant đã có Booking khác không CANCELLED.
- Một sinh viên không được đặt chồng hai lịch, kể cả ở hai consultant khác nhau.
- Dùng transaction và pessimistic lock trên Consultant trước khi kiểm tra để giảm race condition khi đặt cùng lúc.
- Student chỉ hủy NEW/CONFIRMED, trước giờ tư vấn tối thiểu 24h (chính sách đề xuất).

## 5. Đổi mới để áp dụng thực tế

- `ConsultantAccounts` gắn định danh đăng nhập với hồ sơ chuyên viên.
- `ConsultantPackages` bảo đảm chỉ chọn chuyên viên đang cung cấp gói.
- `BookingContacts` giữ thông tin liên hệ tại thời điểm đặt (không phụ thuộc hồ sơ sau này).
- `NotificationOutbox` theo dõi trạng thái gửi tin, tránh mất lịch khi provider gặp lỗi.
- `PasswordResetTokens` dùng token SHA-256 hash, hết hạn sau 20 phút, dùng một lần.
