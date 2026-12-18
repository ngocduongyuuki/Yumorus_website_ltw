# YUMORUS — Hệ thống Thương mại Điện tử Nước Hoa Chính Hãng Cao Cấp

> **Wear The Mystery** — Dự án web bán nước hoa chính hãng được chuyển đổi (migrate) và tái kiến trúc từ nền tảng ASP.NET Core sang **Java Spring Boot** theo mô hình phân tầng chuẩn (Controller – Service – Repository – Entity/DTO).

---

## 1. Mô tả hệ thống & Phạm vi nghiệp vụ

Hệ thống cung cấp nền tảng mua sắm nước hoa trực tuyến với đầy đủ các phân hệ:
- **Khách hàng (Storefront):** Trang chủ, tìm kiếm & lọc sản phẩm theo danh mục (`Category`), xem chi tiết sản phẩm (`Product`) & đánh giá xác thực (`ProductReview`), giỏ hàng (`UserCart`), danh sách yêu thích (`UserWishlist`).
- **Đặt hàng & Thanh toán:** Tính phí vận chuyển theo khu vực/kho hàng, hỗ trợ COD & Chuyển khoản VietQR, theo dõi trạng thái đơn hàng (`Order`).
- **Tài khoản & Thành viên:** Đăng ký/Đăng nhập, xác thực Email/OTP, quên mật khẩu, quản lý hồ sơ và hạng thành viên VIP (`UserProfile`).
- **Trợ lý AI tư vấn mùi hương:** Tích hợp API tư vấn nước hoa thông minh (`/api/ai-advisor/chat`).
- **Quản trị (Admin):** Dashboard thống kê, quản lý Sản phẩm, Danh mục, Đơn hàng, Đánh giá, Kho hàng & VietQR.

---

## 2. Công nghệ sử dụng

| Thành phần | Công nghệ / Phiên bản |
| :--- | :--- |
| **Ngôn ngữ** | Java 21 (LTS) |
| **Framework** | Spring Boot 3.4.4 |
| **Web & API** | Spring Web MVC |
| **Truy cập dữ liệu** | Spring Data JPA (Hibernate) |
| **Cơ sở dữ liệu** | Microsoft SQL Server (`mssql-jdbc`) |
| **Giao diện (SSR)** | Thymeleaf + `thymeleaf-extras-springsecurity6` + Bootstrap 5 + FontAwesome |
| **Bảo mật** | Spring Security 6 |
| **Validation & Mail** | Spring Boot Starter Validation, Spring Boot Starter Mail |
| **Tiện ích & Build** | Lombok, Spring Boot DevTools, Apache Maven |

---

## 3. Cấu trúc thư mục chuẩn

```text
yumorus_wbh/
├── pom.xml
├── .gitignore
├── application-secret.properties          # (Local only - KHÔNG commit lên Git)
├── README.md
└── src/
    ├── main/
    │   ├── java/com/yumorus/wbh/
    │   │   ├── YumorusWbhApplication.java
    │   │   ├── config/                    # Cấu hình Security, Web, Bean
    │   │   ├── controller/                # MVC & REST Controllers
    │   │   ├── dto/                       # Request / Response DTOs
    │   │   ├── entity/                    # JPA Entities ánh xạ SQL Server
    │   │   ├── repository/                # Spring Data JPA Repositories
    │   │   └── service/                   # Business Logic Services
    │   └── resources/
    │       ├── application.properties     # Cấu hình chung (chỉ chứa placeholder)
    │       ├── static/                    # CSS, JS, Images, Lib (Bootstrap/jQuery/FA)
    │       └── templates/                 # Giao diện Thymeleaf (HTML)
    └── test/java/com/yumorus/wbh/
```

---

## 4. Hướng dẫn cài đặt & Chạy dự án (Local)

### Bước 1: Chuẩn bị môi trường
- Cài đặt **JDK 21** và **Maven 3.9+** (hoặc dùng IDE IntelliJ IDEA / VS Code).
- Đảm bảo **SQL Server** đang chạy và đã có database `ecommerceDB`.

### Bước 2: Tạo file cấu hình bí mật `application-secret.properties`
File `src/main/resources/application.properties` đã cấu hình tự động đọc `application-secret.properties` tại thư mục gốc (`spring.config.import=optional:file:./application-secret.properties`), và file này đã được `.gitignore` chặn tuyệt đối.

Tạo file `application-secret.properties` ở thư mục gốc dự án (cùng cấp `pom.xml`) với nội dung mẫu sau và điền thông tin máy bạn:

```properties
# Database (SQL Server)
spring.datasource.url=jdbc:sqlserver://localhost:1433;databaseName=ecommerceDB;encrypt=true;trustServerCertificate=true
spring.datasource.username=sa
spring.datasource.password=YOUR_LOCAL_SQL_PASSWORD

# AI Advisor API Keys
app.ai.gemini.api-key=YOUR_GEMINI_API_KEY
app.ai.groq.api-key=YOUR_GROQ_API_KEY
app.ai.groq.model=openai/gpt-oss-120b

# Email SMTP (Gmail App Password)
spring.mail.host=smtp.gmail.com
spring.mail.port=587
spring.mail.username=YOUR_EMAIL@gmail.com
spring.mail.password=YOUR_EMAIL_APP_PASSWORD

# JWT (tùy chọn khi chạy local; BẮT BUỘC khi deploy - tạo bằng: openssl rand -base64 64)
jwt.secret=YOUR_BASE64_SECRET_AT_LEAST_256_BIT

# (Tùy chọn) Tài khoản ADMIN tự tạo khi khởi động - tiện test phân quyền
app.admin.email=admin@yumorus.local
app.admin.password=Admin@123
```

> **Bảo mật (JWT + OTP):** REST API `/api/**` xác thực bằng header `Authorization: Bearer <accessToken>` (đăng nhập qua `POST /api/auth/login`).
> Role (`entity/Role`): `USER` (mặc định khi đăng ký), `VENDOR` (kế thừa quyền `USER`), `ADMIN`, `SHIPPER` — phân quyền bằng `@PreAuthorize("hasRole('VENDOR')")`.
> Tính năng này thêm bảng `otp_tokens`, `refresh_tokens`, `revoked_tokens` và cột `users.password_changed_at`.

### Bước 3: Build & Chạy ứng dụng
```bash
mvn clean compile
mvn spring-boot:run
```
Truy cập trình duyệt tại: `http://localhost:8080`

---

## 4.1. Bảo mật, Profile & Phân hệ Vendor (Phương Như)

**Tài khoản & bảo mật**
- Trang web: `/login`, `/register` → `/verify-otp` (OTP 6 số qua email, hết hạn 5 phút), `/forgot-password` → `/reset-password`.
- REST API (JWT): `POST /api/auth/{register|verify-otp|resend-otp|login|refresh-token|logout|forgot-password|reset-password}`, `GET /api/auth/me`.
- Role (`entity/Role`): `USER`, `VENDOR` (kế thừa toàn bộ quyền `USER`), `ADMIN`, `SHIPPER`. Đăng nhập web xong tự chuyển: ADMIN → `/admin`, VENDOR → `/vendor`, SHIPPER → `/shipper`.
- Lấy user đang đăng nhập trong controller: `@AuthenticationPrincipal UserPrincipal me` → `me.getId()`, `me.getEmail()`, `me.getRole()`.

**Profile** (`/profile`): sửa họ tên/SĐT, đổi mật khẩu; `/profile/addresses`: nhiều địa chỉ nhận hàng (tối đa 10, 1 địa chỉ mặc định).

**Vendor** (`/vendor/**`): USER bấm "Đăng ký mở shop" (`/vendor/register`) → thành VENDOR ngay. Gồm: tổng quan & thống kê doanh thu (chỉ tính đơn `DELIVERED`), trang chủ shop (logo/banner Cloudinary, trang công khai `/shops/{id}`), sản phẩm (upload ảnh Cloudinary), đơn hàng 7 trạng thái (shop được *Xác nhận* hoặc *Hủy* kèm lý do, hủy thì hoàn kho), voucher.

**WebSocket** `/ws/notifications`: thông báo realtime (toast) cho user đang online — đơn đổi trạng thái → báo khách; đơn mới → báo chủ shop.

**Dành cho các module khác**
| Cần làm | Gọi |
| :--- | :--- |
| Checkout: mỗi đơn thuộc 1 shop | gán `order.setShop(product.getShop())` (tách đơn theo shop) |
| Checkout: báo chủ shop có đơn mới | `notificationService.notifyNewOrder(order)` |
| Checkout: áp voucher của shop | `voucherService.calculateDiscount(shopId, code, subtotal)` rồi `voucherService.markUsed(shopId, code)` |
| Checkout: địa chỉ mặc định của khách | `addressService.getDefault(userId)` |
| Shipper: báo khách khi đổi trạng thái | `notificationService.sendToUser(userId, "ORDER_STATUS", title, message, "/myorders")` |

**Dữ liệu mẫu (chỉ máy local):** thêm `app.demo-data.enabled=true` vào `application-secret.properties` → tự tạo danh mục, `vendor@yumorus.local / Vendor@123` (có shop, sản phẩm, đơn 7 trạng thái trong 6 tháng) và `customer@yumorus.local / Customer@123`.

**Thay đổi Entity chung:** `User.passwordChangedAt`, `Product.shop`, `Order.shop`; bảng mới `addresses`, `shops`, `vouchers`, `otp_tokens`, `refresh_tokens`, `revoked_tokens`. Bật `hibernate.use_nationalized_character_data` để lưu tiếng Việt dạng NVARCHAR.

---

## 5. Bảng phân công nhiệm vụ (5 thành viên)

| STT | Vai trò | Họ và tên | Module phụ trách chính | Nhánh Git mẫu |
| :-: | :--- | :--- | :--- | :--- |
| 1 | **Nhóm trưởng** | `[Điền tên Nhóm trưởng]` | Khung kiến trúc, `SecurityConfig`, Auth/OTP, Entity lõi, Review & Merge PR | `feat/auth-security` |
| 2 | **Thành viên 1** | `[Điền tên Thành viên 1]` | Quản lý Danh mục (`Category`), Sản phẩm (`Product`), Tìm kiếm & Lọc | `feat/product-catalog` |
| 3 | **Thành viên 2** | `[Điền tên Thành viên 2]` | Giỏ hàng (`Cart`), Yêu thích (`Wishlist`), Đánh giá sản phẩm (`Review`) | `feat/cart-wishlist-review` |
| 4 | **Thành viên 3** | `[Điền tên Thành viên 3]` | Thanh toán (`Checkout`), Đơn hàng (`Order`), Phí ship & VietQR | `feat/checkout-orders` |
| 5 | **Thành viên 4** | `[Điền tên Thành viên 4]` | Trang quản trị (`Admin` Dashboard, CRUD Admin) & Trợ lý AI Advisor | `feat/admin-ai-advisor` |

---

## 6. Quy ước Git Workflow

1. **Các nhánh chính:**
   - `main`: Nhánh ổn định, chỉ chứa code đã kiểm thử (chỉ Nhóm trưởng merge từ `develop`).
   - `develop`: Nhánh tích hợp chung của cả nhóm.
2. **Quy tắc nhánh tính năng:**
   - Luôn tách nhánh mới từ `develop` trước khi code:
     ```bash
     git checkout develop
     git pull origin develop
     git checkout -b feat/<ten-chuc-nang>
     ```
   - Ví dụ: `feat/product-catalog`, `feat/cart-session`, `fix/checkout-shipping`.
3. **Quy tắc Commit & Pull Request:**
   - Commit message rõ ràng theo chuẩn: `feat: ...`, `fix: ...`, `refactor: ...`, `docs: ...`.
   - **Không bao giờ** commit `application-secret.properties`, file `.bak`, hoặc mật khẩu thật.
   - Tạo Pull Request (PR) vào `develop` và chờ Nhóm trưởng review trước khi merge.
