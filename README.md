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

## 4.2. Phân hệ Guest + User: mua sắm, thanh toán, đánh giá (Tuyết Như)

**Guest (không cần đăng nhập)**
- `/home`: trang chủ, mục "Bán chạy" chỉ lấy sản phẩm **đã bán > 10** (tính từ đơn `DELIVERED`), xếp giảm dần, bấm "Xem thêm" để tải tiếp (lazy load).
- `/products`: tìm kiếm + lọc đa tiêu chí (từ khóa, danh mục, thương hiệu, khoảng giá, số sao, đang giảm giá) và sắp xếp. Giá trị lọc sai thì báo và bỏ qua, không lỗi trang.
- `/categories`, `/categories/{id}`: **Top 20** sản phẩm theo 4 tab *Mới nhất / Bán chạy / Đánh giá / Yêu thích*, 10 sản phẩm/trang.
- `/products/{id}`: chi tiết sản phẩm, đánh giá (có phân trang), sản phẩm liên quan.

**User (role `USER`, `VENDOR` cũng dùng được)**
| Chức năng | Đường dẫn | Ghi chú |
| :--- | :--- | :--- |
| Thích sản phẩm | `POST /wishlist/toggle/{id}` (AJAX), `/wishlist` | Lưu bảng `wishlists` |
| Sản phẩm đã xem | `/viewed` | Tự lưu khi mở trang chi tiết (bảng `viewed_products`) |
| Giỏ hàng | `/cart` | Lưu DB, **nhóm theo shop**, kiểm tra tồn kho, không mua được hàng của chính shop mình |
| Thanh toán | `/checkout` | Chọn/thêm địa chỉ, nhà vận chuyển, voucher từng shop, **COD** hoặc **VNPAY**; mỗi shop tách 1 đơn, trừ kho ngay |
| Đơn mua | `/myorders` | 6 tab: Đơn hàng mới, Đã xác nhận, Đang giao, Đã giao, Hủy, Trả hàng - Hoàn tiền. Hủy đơn khi còn chờ xác nhận (hoàn kho); trả hàng trong 7 ngày sau khi giao |
| Đánh giá | `/reviews/new?orderId=&productId=` | Chỉ sản phẩm **đã mua và đã giao**, 1–5 sao, nội dung ≥ 50 ký tự, tối đa 5 ảnh + 1 video (Cloudinary) |

**Cấu hình thêm trong `application-secret.properties`** (không có thì COD vẫn chạy, VNPAY báo "chưa cấu hình")
```properties
vnpay.tmn-code=YOUR_VNPAY_TMN_CODE
vnpay.hash-secret=YOUR_VNPAY_HASH_SECRET
# Khi deploy: vnpay.return-url=https://<domain>/payment/vnpay/return
```
Đăng ký VNPAY sandbox miễn phí tại https://sandbox.vnpayment.vn/devreg/. Thẻ test: NCB `9704198526191432198`, `NGUYEN VAN A`, `07/15`, OTP `123456`.

**Tài khoản cá nhân đang dùng tạm để test (cần thay khi ghép code)**

Code **không chứa khóa nào**. Mọi khóa chỉ nằm trong `application-secret.properties` trên máy Tuyết Như (không push). Hiện Như đang dùng tài khoản cá nhân cho 2 dịch vụ sau:

| Dịch vụ | Dùng ở đâu trong phần Guest + User | Dòng cấu hình cần thay | Cách lấy khóa của nhóm |
| :--- | :--- | :--- | :--- |
| Cloudinary | Ảnh/video khi khách đánh giá sản phẩm và ảnh minh chứng trả hàng (`ReviewMediaService`, lưu vào thư mục `yumorus/reviews`, `yumorus/returns`) | `cloudinary.cloud-name`, `cloudinary.api-key`, `cloudinary.api-secret` | Cloudinary Console → Settings → API Keys |
| VNPAY sandbox | Thanh toán online khi đặt hàng và nút "Thanh toán lại" (`VnpayService`, `VnpayController`) | `vnpay.tmn-code`, `vnpay.hash-secret` | Đăng ký tại https://sandbox.vnpayment.vn/devreg/ → mã gửi về email |

Cách thay: nhóm trưởng mở `application-secret.properties` chung, sửa các dòng trên thành khóa của nhóm, gửi lại file cho cả nhóm, rồi chạy lại app. **Không cần sửa code.** Nếu deploy lên server thì thêm `vnpay.return-url=https://<domain>/payment/vnpay/return` và khai báo IPN URL `https://<domain>/payment/vnpay/ipn` trong trang quản lý VNPAY.

Lưu ý: ảnh đánh giá đã upload bằng tài khoản Cloudinary cũ vẫn xem được bình thường. Giao dịch VNPAY test cũ chỉ hiện trong trang quản lý sandbox của tài khoản cũ.

**Dữ liệu mẫu: tạo bằng code Java, không dùng file SQL**

Repo không đưa file `.sql` lên. Bảng do Hibernate tự tạo khi chạy (`ddl-auto=update`), còn dữ liệu mẫu do 3 file Java trong `config/` tự thêm khi app khởi động. Chỉ cần tạo database trống `ecommerceDB` rồi chạy app.

| File | Tạo dữ liệu gì | Khi nào chạy | Tắt |
| :--- | :--- | :--- | :--- |
| `config/StorefrontDataSeeder.java` | 5 danh mục, 5 shop + 5 tài khoản chủ shop (`shop.official@yumorus.local`... / `Vendor@123`), 101 sản phẩm dùng ảnh có sẵn trong `static/images/perfumes/`, 10 khách `khach01..khach10@yumorus.local / Customer@123` kèm địa chỉ, khoảng 1.650 đơn đã giao (tạo số "đã bán"), đánh giá ≥ 50 ký tự, lượt yêu thích, 2 voucher mỗi shop (`YUMO10`, `YUMO50K`, `NICHE10`, `NICHE50K`...) | Lần chạy đầu; bỏ qua nếu đã có `shop.official@yumorus.local` | `app.storefront-seed.enabled=false` |
| `config/OrderHistoryDemoSeeder.java` | 7 đơn mẫu cho `khach01` ở đủ trạng thái (Đã xác nhận, Đang lấy hàng, Đang giao, Đã hủy, Giao thất bại, 2 đơn vừa giao) để test trang Đơn mua | Chạy sau seeder trên; bỏ qua nếu `khach01` đã có đơn Đã xác nhận | `app.storefront-seed.enabled=false` |
| `config/ShippingCarrierSeeder.java` | 3 nhà vận chuyển: GHTK 25.000đ, GHN 32.000đ, Hỏa tốc 2H 55.000đ | Chỉ khi bảng `shipping_carriers` trống | Tự bỏ qua khi Admin đã có dữ liệu |

Các seeder **không xóa, không sửa** dữ liệu có sẵn, chỉ thêm khi chưa có. Danh mục trùng tên thì dùng lại, không tạo trùng.

**Phần làm trước giúp thành viên khác** (để thanh toán và đơn mua chạy được; chỉ làm phần tối thiểu, phần còn lại vẫn là của người được phân công)
| Thuộc nhiệm vụ của | Như đã làm | Để lại cho người phụ trách |
| :--- | :--- | :--- |
| **Phương Vy** (Admin: quản lý nhà vận chuyển) | Entity `ShippingCarrier` + `ShippingCarrierRepository`; `ShippingCarrierService` **chỉ đọc** (lấy danh sách đang hoạt động, phí ship) dùng ở trang thanh toán; `config/ShippingCarrierSeeder` tự thêm 3 nhà vận chuyển mẫu (GHTK 25.000đ, GHN 32.000đ, Hỏa tốc 2H 55.000đ) **chỉ khi bảng trống** | Trang Admin thêm/sửa/xóa/ẩn nhà vận chuyển, giảm phí ship toàn sàn, phân công đơn cho Shipper. Vy dùng lại đúng bảng `shipping_carriers`, **không tạo bảng mới** |
| **Phương Như** (Vendor: xử lý đơn) | Phía khách gửi yêu cầu Trả hàng - Hoàn tiền (lý do, mô tả, ảnh) và gửi thông báo WebSocket cho chủ shop | Shop duyệt / từ chối / xác nhận hoàn tiền: cập nhật `return_requests.status` (`REQUESTED` → `APPROVED` → `REFUNDED` hoặc `REJECTED`) và `shop_note` |

**Trang chủ `/` (đã xong):** vào `/` hoặc đăng nhập bằng tài khoản khách đều tự chuyển sang trang chủ thật `/home`, nhờ file `config/StorefrontHomeRedirect.java`. Không sửa `HomeController` / `index.html` của nhóm trưởng.

**Database: bảng mới (nhóm chưa có sẵn, Hibernate tự tạo khi chạy)**
| Bảng (Entity) | Cột chính | Vì sao cần |
| :--- | :--- | :--- |
| `viewed_products` (`ViewedProduct`) | `user_id`, `product_id`, `view_count`, `viewed_at` | Lưu sản phẩm đã xem của từng khách |
| `shipping_carriers` (`ShippingCarrier`) | `name`, `fee`, `estimated_time`, `description`, `active` | Nhóm chưa có bảng nhà vận chuyển (phần của Phương Vy, xem bảng trên) |
| `order_payments` (`OrderPayment`, enum `PaymentStatus`) | `order_id` (1-1 với `orders`), `txn_ref`, `payment_method`, `payment_status`, `carrier_id/name`, `subtotal`, `voucher_code`, `discount_amount`, `gateway_transaction_no`, `paid_at` | `Order` có sẵn không có cột cho thanh toán online, mã giao dịch VNPAY và voucher → lưu riêng để **không sửa entity `Order`** |
| `return_requests` (`ReturnRequest`, enum `ReturnStatus`) | `order_id` (1-1), `user_id`, `reason`, `description`, `evidence_urls`, `refund_amount`, `status`, `shop_note` | `OrderStatus` có sẵn không có trạng thái "Trả hàng - Hoàn tiền" → lưu riêng để **không sửa enum `OrderStatus`** |

Bảng có sẵn được dùng lại, **không thêm/sửa cột**: `cart_items`, `wishlists`, `product_reviews`, `orders`, `order_details`, `products`, `addresses`, `vouchers`, `shops`.

**Thay đổi file chung:** không sửa file code có sẵn nào (chỉ thêm file mới); README thêm mục 4.2 này.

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
