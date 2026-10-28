# MultiMart – Sàn thương mại điện tử đa nhà bán

> **Chủ đề 2:** Xây dựng ứng dụng web quản lý sàn thương mại điện tử đa nhà bán sử dụng **Spring Boot, Spring Security, Spring Data JPA, Thymeleaf và MySQL**.

MultiMart là một marketplace kiểu Shopee/Lazada thu nhỏ: nhiều shop độc lập cùng bán hàng trên một sàn. Khách mua hàng từ nhiều shop trong một lần thanh toán, hệ thống **tự động tách đơn theo shop**, tính phí vận chuyển, voucher, **hoa hồng sàn** và cộng doanh thu vào **ví của từng shop**; quản trị viên duyệt shop, kiểm duyệt sản phẩm và xử lý yêu cầu rút tiền.

---

## 1. Tính năng

### 👤 Khách hàng
- Đăng ký / đăng nhập (BCrypt, remember-me), hồ sơ, đổi mật khẩu, avatar.
- Trang chủ: banner, danh mục, **Flash sale** (đếm ngược), voucher toàn sàn, shop nổi bật, gợi ý, bán chạy, mới nhất.
- Tìm kiếm & lọc sản phẩm: từ khóa, danh mục 2 cấp, khoảng giá, đánh giá, đang giảm giá; sắp xếp theo giá / bán chạy / phổ biến / đánh giá; **gợi ý tìm kiếm tức thì** (autocomplete).
- Chi tiết sản phẩm: thư viện ảnh, giá khuyến mãi, tồn kho, voucher của shop, mô tả, đánh giá & phân bố sao, sản phẩm tương tự, **đã xem gần đây**.
- Giỏ hàng lưu trong DB (thêm bằng AJAX hoặc form), gom nhóm theo shop, kiểm tra tồn kho.
- Thanh toán: chọn địa chỉ (sổ địa chỉ theo **34 tỉnh/thành mới**), ghi chú từng shop, **áp mã giảm giá** (toàn sàn hoặc của shop), hỗ trợ **COD**, **Ví MultiMart** (nạp tiền, thanh toán, hoàn tiền tự động khi hủy đơn) hoặc **thanh toán trực tuyến mã QR (VietPay)** mô phỏng.
- Đơn mua: theo dõi trạng thái (timeline), hủy đơn khi chờ xác nhận, xác nhận đã nhận hàng, **đánh giá sản phẩm**, mua lại.
- Yêu thích sản phẩm, theo dõi shop, thông báo trong ứng dụng (chuông thông báo).
- Đăng ký mở shop (admin duyệt) – một tài khoản có thể vừa mua vừa bán.

### 🏪 Người bán (kênh người bán)
- Dashboard: KPI (đơn hôm nay, chờ xác nhận, GMV, thực nhận, số dư ví, tồn kho thấp, đánh giá...), **biểu đồ doanh thu 14 ngày / 12 tháng**, biểu đồ trạng thái đơn, top sản phẩm, đánh giá mới.
- Quản lý sản phẩm: thêm/sửa/ẩn/xóa, nhiều ảnh, ảnh đại diện, giá khuyến mãi, cập nhật tồn kho nhanh.
- Quản lý đơn hàng theo trạng thái: **xác nhận → giao vận chuyển → đã giao**, hủy đơn (hoàn kho, hoàn tiền), **in hóa đơn**.
- Voucher riêng của shop (giảm % / số tiền, giảm tối đa, đơn tối thiểu, số lượng, giới hạn mỗi khách, thời hạn).
- Phản hồi đánh giá của khách.
- Ví shop: lịch sử giao dịch, **yêu cầu rút tiền** về tài khoản ngân hàng.
- Cài đặt shop: thông tin, logo, ảnh bìa, tài khoản ngân hàng.

### 🛡️ Quản trị viên
- Dashboard toàn sàn: GMV, **hoa hồng thu được**, đơn hàng, người dùng, shop, biểu đồ, top shop, top sản phẩm.
- Duyệt / từ chối / tạm khóa shop (tự động cấp quyền SELLER khi duyệt, **phiên đăng nhập được làm mới ngay** không cần đăng nhập lại).
- Quản lý người dùng: khóa/mở khóa, phân quyền.
- Quản lý danh mục 2 cấp, kiểm duyệt (khóa/mở khóa) sản phẩm, xem toàn bộ đơn hàng.
- Voucher toàn sàn, banner trang chủ.
- Duyệt / từ chối **yêu cầu rút tiền** (từ chối sẽ hoàn tiền về ví shop).
- Cấu hình hệ thống: tỷ lệ hoa hồng, phí ship, ngưỡng freeship, thông tin sàn.

### ⚙️ Nghiệp vụ nổi bật
| Nghiệp vụ | Cách xử lý |
|---|---|
| Tách đơn | Mỗi lần đặt hàng tạo **một đơn cho mỗi shop**, gom bằng `checkoutGroup`; thanh toán online áp dụng cho cả nhóm. |
| Phí vận chuyển | Tính theo từng shop; miễn phí khi tiền hàng của shop ≥ ngưỡng cấu hình. |
| Voucher | Voucher shop chỉ giảm cho đơn của shop đó; voucher toàn sàn được **phân bổ theo tỷ lệ tiền hàng** của từng shop. Kiểm tra thời hạn, số lượng, giới hạn/khách, đơn tối thiểu. |
| Tồn kho | Trừ kho khi đặt (khóa bi quan `SELECT ... FOR UPDATE`), hoàn kho khi hủy. |
| Hoa hồng & ví | Khi đơn hoàn thành: `hoa hồng = (tiền hàng − giảm giá) × tỷ lệ`, phần còn lại cộng vào ví shop kèm lịch sử giao dịch. |
| Trạng thái đơn | `PENDING → CONFIRMED → SHIPPING → DELIVERED → COMPLETED` hoặc `CANCELLED`; lưu lịch sử từng bước; job tự hoàn thành đơn đã giao quá 7 ngày. |
| Đánh giá | Chỉ đánh giá sản phẩm trong đơn đã hoàn thành, mỗi sản phẩm một lần; cập nhật điểm trung bình sản phẩm & shop. |

---

## 2. Công nghệ

| Thành phần | Công nghệ |
|---|---|
| Ngôn ngữ / Build | Java 21, Maven (có Maven Wrapper `mvnw`) |
| Framework | Spring Boot 3.5.16: Spring MVC, Spring Security 6, Spring Data JPA (Hibernate 6), Validation, Actuator |
| Giao diện | Thymeleaf 3 + Layout Dialect, Bootstrap 5.3 (tuỳ biến sâu bằng CSS variables), Bootstrap Icons, Chart.js, JavaScript thuần |
| CSDL | MySQL 8 (H2 in-memory cho test) |
| Khác | Lombok, Spring Boot DevTools, Docker Compose |

### 🎨 Hệ thống thiết kế "Ink & Teal"
- Bảng màu riêng: nền kem ấm, chữ **ink navy**, điểm nhấn **teal** (hành động chính) và **terracotta** (giá, khuyến mãi) – không dùng màu mặc định của Bootstrap.
- Font hiển thị **Space Grotesk** cho tiêu đề/giá/số liệu, **Be Vietnam Pro** cho nội dung (hỗ trợ tiếng Việt đầy đủ).
- Header tối, hero dạng **bento grid**, thẻ sản phẩm với ảnh lồng bo góc, nút "Thêm vào giỏ" hiện khi rê chuột, voucher dạng vé xé, dashboard sidebar sáng kiểu SaaS.
- **Chế độ tối** (nút mặt trăng trên header, lưu lựa chọn trong trình duyệt), hiệu ứng xuất hiện khi cuộn, ảnh mờ dần khi tải, tôn trọng `prefers-reduced-motion`.
- Toàn bộ token màu/bo góc/bóng nằm ở đầu `static/css/app.css` – đổi thương hiệu chỉ cần sửa vài biến.

---

## 3. Cài đặt & chạy

### Yêu cầu
- JDK 17 trở lên (khuyến nghị 21).
- MySQL 8 **hoặc** Docker Desktop.
- Không cần cài Maven (đã có `mvnw` / `mvnw.cmd`).

### Bước 1 – Khởi động MySQL
**Cách A (Docker – khuyến nghị):**
```bash
docker compose up -d
```
Tạo container MySQL 8.4, database `multimart`, user `root` / mật khẩu `root`, cổng 3306.

**Cách B (MySQL cài sẵn):** tạo database (hoặc để ứng dụng tự tạo nhờ `createDatabaseIfNotExist=true`):
```sql
CREATE DATABASE multimart CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
Sau đó chỉnh `spring.datasource.username/password` trong `src/main/resources/application.properties` hoặc đặt biến môi trường `DB_USER`, `DB_PASSWORD`.

### Bước 2 – Chạy ứng dụng
```bash
# Windows
mvnw.cmd spring-boot:run
# macOS / Linux
./mvnw spring-boot:run
```
Hoặc mở thư mục dự án bằng IntelliJ IDEA → chạy `MultiMartApplication`.

Mở trình duyệt: **http://localhost:8080**

Lần chạy đầu tiên, khi database trống, ứng dụng **tự sinh dữ liệu mẫu** (tài khoản, 12 nhóm danh mục, 8 shop, ~70 sản phẩm kèm ảnh, voucher, banner, ~50 đơn hàng, đánh giá...). Tắt bằng `app.seed=false`.

### Chạy toàn bộ bằng Docker (không cần JDK)
```bash
docker compose --profile full up -d --build
```

### Biến môi trường (tuỳ chọn)
| Biến | Mặc định | Ý nghĩa |
|---|---|---|
| `DB_HOST` / `DB_PORT` / `DB_NAME` | `localhost` / `3306` / `multimart` | Kết nối MySQL |
| `DB_USER` / `DB_PASSWORD` | `root` / `root` | Tài khoản MySQL |
| `PORT` | `8080` | Cổng web |
| `APP_UPLOAD_DIR` | `uploads` | Thư mục lưu ảnh upload |
| `APP_SEED` | `true` | Sinh dữ liệu mẫu khi DB trống |

---

## 4. Tài khoản demo

| Vai trò | Email | Mật khẩu |
|---|---|---|
| Quản trị viên | `admin@multimart.vn` | `admin123` |
| Người bán (TechZone Store) | `seller1@multimart.vn` | `123456` |
| Người bán khác | `seller2@multimart.vn` … `seller8@multimart.vn` | `123456` |
| Chủ shop **chờ duyệt** (để demo duyệt shop) | `seller9@multimart.vn` | `123456` |
| Khách hàng | `customer@multimart.vn` (và `customer2`…`customer6`) | `123456` |

Mã giảm giá mẫu: `WELCOME10`, `FREESHIP30`, `MEGA50K`, `SALE20` (toàn sàn); `TECH5`, `FASHION20`, `HOME100K`, `BOOK15`, `BEAUTY50` (của shop).

---

## 5. Kịch bản demo gợi ý
1. **Khách**: đăng nhập `customer@multimart.vn` → tìm "iphone" → thêm vào giỏ (AJAX) → thêm 1 sách của BookWorm → giỏ hàng gom 2 shop → thanh toán, nhập `WELCOME10` (giảm được chia cho 2 đơn) → chọn *Thanh toán trực tuyến* → cổng MultiPay → xác nhận → 2 đơn hàng đã thanh toán.
2. **Người bán**: đăng nhập `seller1@multimart.vn` → Kênh người bán → Đơn hàng → *Xác nhận* → *Giao cho vận chuyển* → *Đã giao* → In hóa đơn.
3. **Khách**: Đơn mua → *Đã nhận hàng* → đánh giá 5 sao. Người bán nhận thông báo, ví được cộng tiền (đã trừ 5% hoa hồng), phản hồi đánh giá.
4. **Người bán**: Ví → Yêu cầu rút tiền. **Admin**: Rút tiền → Duyệt.
5. **Admin**: Shop → duyệt "Hồng Phát Mobile" (`seller9`) → tài khoản đó vào ngay Kênh người bán mà không cần đăng nhập lại; Cấu hình → đổi hoa hồng; Sản phẩm → khóa 1 sản phẩm vi phạm (shop nhận thông báo).

---

## 6. Kiến trúc & cấu trúc mã nguồn

```
src/main/java/com/multimart
├── config/        SecurityConfig, WebConfig (upload), JpaConfig (auditing, scheduling), AppProperties
├── model/         19 entity JPA + enums (OrderStatus, PaymentMethod, Role, ...)
├── repository/    Spring Data JPA (JPQL, Specification động cho tìm kiếm, khóa bi quan)
├── service/       Nghiệp vụ: Checkout, Order, Cart, Voucher, Wallet, Review, Shop, Product, Dashboard, ...
├── dto/           Form (Bean Validation) và view model (CartView, CheckoutPreview, ...)
├── security/      CustomUserDetails, LoginSuccessHandler, PrincipalRefreshFilter (làm mới quyền không cần đăng nhập lại)
├── web/           Controller trả view: store (khách), account, seller, admin + ControllerAdvice
├── api/           REST endpoint AJAX: giỏ hàng, yêu thích, theo dõi, gợi ý tìm kiếm
├── seed/          Sinh dữ liệu mẫu
└── util/          SlugUtil (bỏ dấu tiếng Việt), Fmt (định dạng tiền/ngày trong Thymeleaf), ...
src/main/resources
├── templates/     layout (main, dashboard, auth), fragments, store, account, seller, admin, dashboard, error
└── static/        css/app.css, js/app.js, images/demo (ảnh mẫu)
src/test/java      Unit test + integration test (H2)
```

### Phân quyền (Spring Security)
| URL | Quyền |
|---|---|
| `/`, `/products/**`, `/categories/**`, `/shops/**`, `/vouchers`, `/login`, `/register`, tài nguyên tĩnh | Công khai |
| `/cart`, `/checkout`, `/orders/**`, `/account/**`, `/notifications/**`, `/api/**` | Đã đăng nhập |
| `/seller/register` | Đã đăng nhập |
| `/seller/**` | `ROLE_SELLER` (và shop phải ở trạng thái hoạt động) |
| `/admin/**` | `ROLE_ADMIN` |

Bảo mật khác: mật khẩu BCrypt, CSRF cho form & AJAX (token trong `<meta>`), remember-me, tắt data-binding cho các model attribute dùng chung (`binding = false`) để tránh mass-assignment, kiểm tra quyền sở hữu ở tầng service (shop chỉ thao tác đơn/sản phẩm của mình, khách chỉ xem đơn của mình).

### Sơ đồ thực thể (rút gọn)
```mermaid
erDiagram
    USERS ||--o| SHOPS : "sở hữu"
    USERS ||--o{ ADDRESSES : có
    USERS ||--o{ ORDERS : đặt
    USERS ||--o{ CART_ITEMS : có
    USERS ||--o{ REVIEWS : viết
    USERS ||--o{ NOTIFICATIONS : nhận
    USERS ||--o{ WISHLIST_ITEMS : thích
    USERS ||--o{ SHOP_FOLLOWS : "theo dõi"
    SHOPS ||--o{ PRODUCTS : bán
    SHOPS ||--o{ ORDERS : "nhận đơn"
    SHOPS ||--o{ VOUCHERS : "phát hành"
    SHOPS ||--o{ WALLET_TRANSACTIONS : "biến động ví"
    SHOPS ||--o{ PAYOUTS : "rút tiền"
    CATEGORIES ||--o{ CATEGORIES : "danh mục con"
    CATEGORIES ||--o{ PRODUCTS : chứa
    PRODUCTS ||--o{ PRODUCT_IMAGES : có
    PRODUCTS ||--o{ CART_ITEMS : "nằm trong"
    PRODUCTS ||--o{ ORDER_ITEMS : "được mua"
    PRODUCTS ||--o{ REVIEWS : "được đánh giá"
    ORDERS ||--o{ ORDER_ITEMS : gồm
    ORDERS ||--o{ ORDER_STATUS_HISTORY : "lịch sử"
```
Ngoài ra còn bảng `banners`, `system_settings` (key/value) và `user_roles`.

---

## 7. Kiểm thử
```bash
mvnw.cmd test        # Windows
./mvnw test          # macOS / Linux
```
Test dùng H2 in-memory (profile `test`), gồm: unit test (`SlugUtil`, tính giảm giá `Voucher`), integration test luồng mua hàng (tách đơn, voucher, tồn kho, hoa hồng, vòng đời đơn, cộng ví) và test phân quyền bằng MockMvc.

---

## 8. Ghi chú
- Ảnh sản phẩm mẫu nằm trong `static/images/demo` (không cần internet): ảnh sản phẩm lấy từ Wikimedia Commons (giấy phép tự do, ghi công trong `static/images/demo/CREDITS.txt`), ảnh bìa shop/banner từ loremflickr. Ảnh do người dùng upload lưu tại thư mục `uploads/` (cấu hình `app.upload-dir`).
- Thanh toán trực tuyến là **mô phỏng** (không kết nối cổng thật) nhằm minh họa luồng *chờ thanh toán → đã thanh toán → hoàn tiền khi hủy*.
- Actuator: `GET /actuator/health`.

---

## 9. Tài liệu phân tích, thiết kế & Đặc tả API

| Tài liệu | Nội dung |
|---|---|
| [`docs/SYSTEM_DESIGN.md`](docs/SYSTEM_DESIGN.md) | Phân tích yêu cầu, cây phân cấp chức năng (BPC), ma trận phân quyền Actor/RBAC, thiết kế CSDL 3NF và quy tắc nghiệp vụ cốt lõi (tách đơn, khóa tồn kho, phân bổ voucher, ví & hoa hồng) |
| [`docs/API_SPEC.md`](docs/API_SPEC.md) | Đặc tả chuẩn hóa các RESTful JSON API (`/api/**`) và danh mục toàn bộ endpoint cho Buyer, Seller và Admin |
| [`docs/database.sql`](docs/database.sql) | Kịch bản DDL & dữ liệu mẫu cho 20 bảng quan hệ trên MySQL 8 |
| [`docs/diagrams/`](docs/diagrams/) | Bộ sơ đồ UML hoàn chỉnh: BPC, Use Case tổng quát & phân rã, Activity (AD01–AD12), ERD, Class, Sequence, State, Component và Deployment |

