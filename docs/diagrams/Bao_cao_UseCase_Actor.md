# BÁO CÁO PHÂN TÍCH CHỨC NĂNG, XÁC ĐỊNH ACTOR VÀ USE CASE
**Đề tài:** Xây dựng ứng dụng web quản lý sàn thương mại điện tử đa nhà bán **MultiMart**

---

## 1. Tổng quan kiến trúc hệ thống

Hệ thống **MultiMart** được xây dựng theo kiến trúc **Monolith phân tầng (Layered Architecture)** kết hợp mô hình **MVC (Model – View – Controller)** trên nền tảng **Spring Boot 3.5 (Java 21)** và cơ sở dữ liệu **MySQL 8**.

### Cấu trúc phân tầng:
1. **Tầng Giao diện (Presentation Layer):** Sử dụng **Thymeleaf** kết hợp **Bootstrap 5.3** để kết xuất giao diện phía máy chủ (Server-Side Rendering) và **JavaScript/AJAX** giao tiếp với các REST API cho các thao tác tức thời (thêm giỏ hàng, yêu thích, theo dõi shop, gợi ý tìm kiếm).
2. **Tầng Bảo mật (Security Layer):** Sử dụng **Spring Security 6** kiểm soát xác thực (BCrypt, Remember-Me, CSRF) và phân quyền truy cập theo URL:
   - Các đường dẫn công khai (`/`, `/products/**`, `/categories/**`, `/shops/**`, `/vouchers`, `/login`, `/register`, `/api/search/**`): cho phép truy cập tự do (`permitAll`).
   - Các đường dẫn người dùng đã đăng nhập (`/cart/**`, `/checkout/**`, `/orders/**`, `/account/**`, `/seller/register`): yêu cầu xác thực (`authenticated` / `ROLE_CUSTOMER`).
   - Kênh người bán (`/seller/**`): yêu cầu quyền `ROLE_SELLER` và cửa hàng ở trạng thái hoạt động.
   - Phân hệ quản trị (`/admin/**`): yêu cầu quyền `ROLE_ADMIN`.
3. **Tầng Điều khiển (Controller Layer):** Chia thành 3 phân hệ rõ rệt (`web/store`, `web/seller`, `web/admin`) cùng nhóm `api/` phục vụ AJAX.
4. **Tầng Nghiệp vụ (Service Layer):** Xử lý toàn bộ quy tắc nghiệp vụ cốt lõi: tự động tách đơn hàng theo từng shop khi đặt mua, khóa bi quan (`PESSIMISTIC_WRITE`) trừ tồn kho, phân bổ mã giảm giá toàn sàn theo tỷ lệ giá trị đơn, tính hoa hồng sàn, cộng tiền vào ví người bán và tác vụ định kỳ tự động hoàn tất đơn hàng sau 7 ngày giao thành công.
5. **Tầng Dữ liệu (Data Access Layer):** Sử dụng **Spring Data JPA (Hibernate 6)** với 19 thực thể (Entity) ánh xạ xuống CSDL MySQL.

---

## 2. Biểu đồ phân cấp chức năng (BPC)

Trên cơ sở khảo sát nghiệp vụ sàn thương mại điện tử đa nhà bán, chức năng của hệ thống MultiMart được phân rã thành **10 nhóm chức năng chính (cấp 1)** và **40 chức năng chi tiết (cấp 2)**.

![Biểu đồ phân cấp chức năng MultiMart](BPC_MultiMart.png)

### Danh mục phân cấp chức năng:
- **1. Quản lý tài khoản:** (1.1) Đăng ký tài khoản; (1.2) Đăng nhập / Đăng xuất; (1.3) Cập nhật hồ sơ, đổi mật khẩu; (1.4) Quản lý sổ địa chỉ; (1.5) Xem thông báo; (1.6) Quản lý người dùng.
- **2. Tra cứu sản phẩm:** (2.1) Xem trang chủ & voucher; (2.2) Tìm kiếm, lọc sản phẩm; (2.3) Xem chi tiết sản phẩm; (2.4) Xem thông tin shop; (2.5) Yêu thích sản phẩm; (2.6) Theo dõi shop.
- **3. Quản lý sản phẩm:** (3.1) Quản lý sản phẩm của shop; (3.2) Cập nhật ảnh & tồn kho; (3.3) Quản lý danh mục; (3.4) Kiểm duyệt sản phẩm.
- **4. Quản lý shop:** (4.1) Đăng ký mở shop; (4.2) Cài đặt thông tin shop; (4.3) Duyệt / từ chối shop; (4.4) Khóa / mở khóa shop.
- **5. Mua hàng:** (5.1) Quản lý giỏ hàng; (5.2) Đặt hàng; (5.3) Áp mã giảm giá; (5.4) Thanh toán trực tuyến.
- **6. Quản lý đơn hàng:** (6.1) Theo dõi đơn mua; (6.2) Hủy / nhận hàng / mua lại; (6.3) Xử lý đơn hàng; (6.4) In hóa đơn; (6.5) Xem đơn hàng toàn sàn.
- **7. Quản lý đánh giá:** (7.1) Đánh giá sản phẩm; (7.2) Phản hồi đánh giá.
- **8. Quản lý khuyến mãi:** (8.1) Quản lý voucher shop; (8.2) Quản lý voucher toàn sàn; (8.3) Quản lý banner.
- **9. Quản lý ví & rút tiền:** (9.1) Xem ví & lịch sử giao dịch; (9.2) Yêu cầu rút tiền; (9.3) Duyệt yêu cầu rút tiền.
- **10. Thống kê & cấu hình:** (10.1) Thống kê shop; (10.2) Thống kê toàn sàn; (10.3) Cấu hình hệ thống.

---

## 3. Xác định các tác nhân (Actor)

Dựa trên cơ chế phân quyền của hệ thống (`SecurityConfig` và `Role`), hệ thống MultiMart có **04 tác nhân (Actor)** tương tác trực tiếp:

| STT | Mã Actor | Tên Actor | Mô tả vai trò và phạm vi quyền hạn | Căn cứ kỹ thuật trong hệ thống |
|:---:|:---:|---|---|---|
| 1 | **KVL** | **Khách vãng lai** *(Guest)* | Người dùng truy cập sàn khi chưa đăng nhập. Có thể xem trang chủ, banner, flash sale, danh sách mã giảm giá, tìm kiếm/lọc sản phẩm, xem chi tiết sản phẩm, xem trang cửa hàng, đăng ký tài khoản mới và đăng nhập. | Không phải một giá trị trong `enum Role`; tương ứng với trạng thái ẩn danh truy cập các đường dẫn `permitAll()`. |
| 2 | **KH** | **Khách hàng** *(Customer)* | Người dùng đã có tài khoản và đăng nhập thành công. **Kế thừa toàn bộ quyền của Khách vãng lai**, đồng thời được phép quản lý hồ sơ, sổ địa chỉ, giỏ hàng, đặt hàng & thanh toán, quản lý đơn mua, đánh giá sản phẩm, lưu sản phẩm yêu thích, theo dõi shop, nhận thông báo và gửi yêu cầu đăng ký mở shop. | Mang quyền `ROLE_CUSTOMER`; truy cập phân hệ `web/store` và `api/`. |
| 3 | **NB** | **Người bán** *(Seller)* | Chủ cửa hàng đã đăng ký mở shop và được Quản trị viên phê duyệt. **Kế thừa toàn bộ quyền của Khách hàng** (một tài khoản vừa có thể mua hàng vừa bán hàng), đồng thời được truy cập Kênh người bán để quản lý sản phẩm, xử lý đơn hàng của shop, tạo voucher shop, phản hồi đánh giá, quản lý ví doanh thu, gửi yêu cầu rút tiền và xem thống kê shop. | Tài khoản có đồng thời `ROLE_CUSTOMER` và `ROLE_SELLER`, cửa hàng ở trạng thái `ACTIVE`; truy cập phân hệ `web/seller`. |
| 4 | **QTV** | **Quản trị viên** *(Admin)* | Người vận hành và quản lý toàn bộ sàn thương mại điện tử. Có quyền quản lý người dùng, phê duyệt/khóa shop, quản lý danh mục ngành hàng, kiểm duyệt sản phẩm vi phạm, giám sát đơn hàng toàn sàn, phát hành voucher toàn sàn, quản lý banner, duyệt yêu cầu rút tiền của các shop và cấu hình tham số hệ thống (tỷ lệ hoa hồng, phí vận chuyển, ngưỡng miễn phí vận chuyển). | Mang quyền `ROLE_ADMIN`; truy cập phân hệ `web/admin`. |

**Giải thích thiết kế Actor:**
- **Quan hệ kế thừa (Generalization):** Giữa các tác nhân tồn tại chuỗi kế thừa **`Người bán` ──▷ `Khách hàng` ──▷ `Khách vãng lai`**. Cách mô hình hóa này phản ánh đúng thực tế nghiệp vụ của sàn TMĐT (mọi khách hàng đã đăng nhập đều làm được mọi thao tác tra cứu của khách vãng lai; mọi chủ shop đều xuất phát từ tài khoản khách hàng được cấp thêm quyền bán hàng).
- **Cổng thanh toán trực tuyến (MultiPay) và Tác vụ tự động hoàn tất đơn (`OrderAutoCompleteJob`):** Trong phạm vi dự án, cổng thanh toán MultiPay được xây dựng dưới dạng module mô phỏng nội bộ (`PaymentController`), và tiến trình tự động hoàn tất đơn sau 7 ngày là xử lý nội bộ của hệ thống (`@Scheduled`), do đó không tách thành tác nhân độc lập bên ngoài.

---

## 4. Xác định các ca sử dụng (Use Case)

### 4.1. Danh sách Use Case tổng quát (Cấp 1)

Để đảm bảo **tính nhất quán và liên kết chặt chẽ** với Biểu đồ phân cấp chức năng (BPC), **10 nhóm chức năng cấp 1** của BPC được ánh xạ tương ứng 1–1 thành **10 Use Case tổng quát (UC01 – UC10)** của hệ thống:

| Mã UC | Tên Use Case tổng quát | Tác nhân tham gia trực tiếp | Mô tả tóm tắt mục tiêu nghiệp vụ |
|:---:|---|---|---|
| **UC01** | **Quản lý tài khoản** | Khách vãng lai, Khách hàng, Quản trị viên *(Người bán kế thừa)* | Đăng ký, đăng nhập/đăng xuất, quản lý thông tin cá nhân, mật khẩu, sổ địa chỉ nhận hàng, thông báo và quản trị tài khoản người dùng toàn sàn. |
| **UC02** | **Tra cứu sản phẩm** | Khách vãng lai, Khách hàng *(Người bán kế thừa)* | Duyệt trang chủ, tìm kiếm có gợi ý tức thì, lọc/sắp xếp sản phẩm, xem chi tiết sản phẩm & cửa hàng, lưu sản phẩm yêu thích và theo dõi cửa hàng. |
| **UC03** | **Quản lý sản phẩm** | Người bán, Quản trị viên | Người bán đăng bán, cập nhật thông tin, hình ảnh, giá và tồn kho sản phẩm; Quản trị viên quản lý cây danh mục 2 cấp và kiểm duyệt (khóa/mở khóa) sản phẩm. |
| **UC04** | **Quản lý shop** | Khách hàng, Người bán, Quản trị viên | Khách hàng gửi hồ sơ đăng ký mở shop; Người bán cấu hình thông tin/ngân hàng của shop; Quản trị viên xét duyệt, từ chối hoặc tạm khóa/mở khóa shop. |
| **UC05** | **Mua hàng** | Khách hàng *(Người bán kế thừa)* | Thêm/sửa/xóa sản phẩm trong giỏ hàng (gom theo shop), chọn địa chỉ giao hàng, áp dụng mã giảm giá (shop hoặc toàn sàn), đặt hàng (tự động tách đơn theo shop) và thanh toán (COD hoặc trực tuyến). |
| **UC06** | **Quản lý đơn hàng** | Khách hàng, Người bán, Quản trị viên | Khách hàng theo dõi trạng thái đơn, hủy đơn, xác nhận đã nhận hàng hoặc mua lại; Người bán xác nhận đơn, giao vận chuyển, xác nhận đã giao, in hóa đơn; Quản trị viên tra cứu đơn hàng toàn sàn. |
| **UC07** | **Quản lý đánh giá** | Khách hàng, Người bán | Khách hàng gửi đánh giá sao và nhận xét cho sản phẩm trong đơn đã hoàn thành; Người bán xem và gửi phản hồi cho đánh giá của khách. |
| **UC08** | **Quản lý khuyến mãi** | Người bán, Quản trị viên | Người bán tạo và quản lý mã giảm giá riêng của shop; Quản trị viên quản lý mã giảm giá toàn sàn và banner quảng cáo trang chủ. |
| **UC09** | **Quản lý ví & rút tiền** | Người bán, Quản trị viên | Hệ thống cộng doanh thu sau hoa hồng vào ví shop khi đơn hoàn tất; Người bán xem biến động số dư và lập yêu cầu rút tiền; Quản trị viên duyệt hoặc từ chối (hoàn tiền lại ví). |
| **UC10** | **Thống kê & cấu hình** | Người bán, Quản trị viên | Người bán xem thống kê doanh thu, đơn hàng, sản phẩm bán chạy của shop; Quản trị viên xem thống kê GMV, hoa hồng toàn sàn và cấu hình tham số vận hành hệ thống. |

---

### 4.2. Ma trận phân quyền Actor × Use Case tổng quát

Quy tắc ánh xạ: Một Actor được nối trực tiếp (`✅`) với Use Case tổng quát `UC0n` khi và chỉ khi Actor đó trực tiếp thực hiện ít nhất một Use Case chi tiết (cấp 2) bên trong nhóm `n`.

| Mã UC | Tên Use Case tổng quát | Khách vãng lai (KVL) | Khách hàng (KH) | Người bán (NB) | Quản trị viên (QTV) |
|:---:|---|:---:|:---:|:---:|:---:|
| **UC01** | Quản lý tài khoản | ✅ *(1.1, 1.2)* | ✅ *(1.2–1.5)* | Kế thừa từ KH | ✅ *(1.2, 1.6)* |
| **UC02** | Tra cứu sản phẩm | ✅ *(2.1–2.4)* | ✅ *(2.5, 2.6)* | Kế thừa từ KH | – |
| **UC03** | Quản lý sản phẩm | – | – | ✅ *(3.1, 3.2)* | ✅ *(3.3, 3.4)* |
| **UC04** | Quản lý shop | – | ✅ *(4.1)* | ✅ *(4.2)* | ✅ *(4.3, 4.4)* |
| **UC05** | Mua hàng | – | ✅ *(5.1–5.4)* | Kế thừa từ KH | – |
| **UC06** | Quản lý đơn hàng | – | ✅ *(6.1, 6.2)* | ✅ *(6.3, 6.4)* | ✅ *(6.5)* |
| **UC07** | Quản lý đánh giá | – | ✅ *(7.1)* | ✅ *(7.2)* | – |
| **UC08** | Quản lý khuyến mãi | – | – | ✅ *(8.1)* | ✅ *(8.2, 8.3)* |
| **UC09** | Quản lý ví & rút tiền | – | – | ✅ *(9.1, 9.2)* | ✅ *(9.3)* |
| **UC10** | Thống kê & cấu hình | – | – | ✅ *(10.1)* | ✅ *(10.2, 10.3)* |

---

### 4.3. Bảng đặc tả ánh xạ Use Case phân rã (Cấp 2) và Mã nguồn

Bảng dưới đây thể hiện sự liên kết xuyên suốt từ **Chức năng BPC cấp 1 → Use Case phân rã cấp 2 → Actor thực hiện → Quan hệ UML (`include` / `extend`) → Lớp Controller xử lý trong mã nguồn**:

| Nhóm UC (Cấp 1) | Mã UC Cấp 2 | Tên Use Case phân rã | Actor | Quan hệ UML (`include` / `extend`) | Lớp Controller & Endpoint ánh xạ |
|---|:---:|---|---|---|---|
| **UC01. Quản lý tài khoản** | UC01.1 | Đăng ký tài khoản | KVL | – | `AuthController` (`GET/POST /register`) |
| | UC01.2 | Đăng nhập / Đăng xuất | KVL, KH, QTV | – | Spring Security (`/login`, `POST /logout`) |
| | UC01.3 | Cập nhật hồ sơ, đổi mật khẩu | KH | `«include»` Đăng nhập | `AccountController` (`/account/profile`, `/account/password`) |
| | UC01.4 | Quản lý sổ địa chỉ | KH | `«include»` Đăng nhập | `AccountController` (`/account/addresses/**`) |
| | UC01.5 | Xem thông báo | KH | `«include»` Đăng nhập | `AccountController` (`/notifications/**`) |
| | UC01.6 | Quản lý người dùng (khóa/mở, quyền) | QTV | `«include»` Đăng nhập | `AdminUserController` (`/admin/users/**`) |
| **UC02. Tra cứu sản phẩm** | UC02.1 | Xem trang chủ & voucher | KVL | – | `HomeController` (`/`, `/vouchers`, `/about`) |
| | UC02.2 | Tìm kiếm, lọc sản phẩm (gợi ý tức thì) | KVL | – | `ProductController` (`/products`, `/categories/{slug}`), `SearchApiController` |
| | UC02.3 | Xem chi tiết sản phẩm | KVL | – | `ProductController` (`/products/{slug}`) |
| | UC02.4 | Xem thông tin shop | KVL | – | `ShopController` (`/shops`, `/shops/{slug}`) |
| | UC02.5 | Yêu thích sản phẩm | KH | `«include»` Đăng nhập | `WishlistApiController` (`/api/wishlist/toggle`), `AccountController` |
| | UC02.6 | Theo dõi shop | KH | `«include»` Đăng nhập | `ShopApiController` (`/api/shops/{id}/follow`), `AccountController` |
| **UC03. Quản lý sản phẩm** | UC03.1 | Quản lý sản phẩm của shop (thêm/sửa/ẩn/xóa) | NB | `«include»` Đăng nhập | `SellerProductController` (`/seller/products/**`) |
| | UC03.2 | Cập nhật ảnh & tồn kho | NB | `«extend»` UC03.1 | `SellerProductController` (`/{id}/stock`, `/{id}/images/**`) |
| | UC03.3 | Quản lý danh mục 2 cấp | QTV | `«include»` Đăng nhập | `AdminCategoryController` (`/admin/categories/**`) |
| | UC03.4 | Kiểm duyệt sản phẩm (khóa/mở khóa) | QTV | `«include»` Đăng nhập | `AdminProductController` (`/admin/products/{id}/ban\|unban`) |
| **UC04. Quản lý shop** | UC04.1 | Đăng ký mở shop | KH | `«include»` Đăng nhập | `SellerRegistrationController` (`/seller/register`) |
| | UC04.2 | Cài đặt thông tin shop & ngân hàng | NB | `«include»` Đăng nhập | `SellerShopController` (`/seller/shop`) |
| | UC04.3 | Duyệt / từ chối hồ sơ mở shop | QTV | `«include»` Đăng nhập | `AdminShopController` (`/admin/shops/{id}/approve\|reject`) |
| | UC04.4 | Tạm khóa / mở khóa shop | QTV | `«include»` Đăng nhập | `AdminShopController` (`/admin/shops/{id}/suspend\|activate`) |
| **UC05. Mua hàng** | UC05.1 | Quản lý giỏ hàng (thêm/sửa/xóa) | KH | `«include»` Đăng nhập | `CartController` (`/cart/**`), `CartApiController` (`/api/cart/**`) |
| | UC05.2 | Đặt hàng (tách đơn theo từng shop) | KH | `«include»` UC05.1 | `CheckoutController` (`GET/POST /checkout`) |
| | UC05.3 | Áp mã giảm giá (shop / toàn sàn) | KH | `«extend»` UC05.2 | `CheckoutController`, `VoucherService` |
| | UC05.4 | Thanh toán trực tuyến (MultiPay) | KH | `«extend»` UC05.2 | `PaymentController` (`/payment/{group}/confirm\|cancel`) |
| **UC06. Quản lý đơn hàng** | UC06.1 | Theo dõi đơn mua & lịch sử trạng thái | KH | `«include»` Đăng nhập | `OrderController` (`/orders`, `/orders/{code}`) |
| | UC06.2 | Hủy đơn / Xác nhận đã nhận / Mua lại | KH | `«extend»` UC06.1 | `OrderController` (`/{code}/cancel\|received\|reorder`) |
| | UC06.3 | Xử lý đơn hàng (xác nhận → giao → đã giao, hủy) | NB | `«include»` Đăng nhập | `SellerOrderController` (`/seller/orders/{code}/confirm\|ship\|deliver\|cancel`) |
| | UC06.4 | In hóa đơn bán hàng | NB | `«extend»` UC06.3 | `SellerOrderController` (`/seller/orders/{code}/invoice`) |
| | UC06.5 | Xem & giám sát đơn hàng toàn sàn | QTV | `«include»` Đăng nhập | `AdminOrderController` (`/admin/orders/**`) |
| **UC07. Quản lý đánh giá** | UC07.1 | Đánh giá sản phẩm sau khi hoàn tất đơn | KH | `«extend»` UC06.1 | `OrderController` (`GET/POST /orders/{code}/review`) |
| | UC07.2 | Phản hồi đánh giá của khách hàng | NB | `«include»` Đăng nhập | `SellerReviewController` (`/seller/reviews/{id}/reply`) |
| **UC08. Quản lý khuyến mãi** | UC08.1 | Quản lý voucher của shop | NB | `«include»` Đăng nhập | `SellerVoucherController` (`/seller/vouchers/**`) |
| | UC08.2 | Quản lý voucher toàn sàn | QTV | `«include»` Đăng nhập | `AdminVoucherController` (`/admin/vouchers/**`) |
| | UC08.3 | Quản lý banner trang chủ | QTV | `«include»` Đăng nhập | `AdminBannerController` (`/admin/banners/**`) |
| **UC09. Quản lý ví & rút tiền** | UC09.1 | Xem số dư ví & lịch sử biến động | NB | `«include»` Đăng nhập | `SellerWalletController` (`GET /seller/wallet`) |
| | UC09.2 | Gửi yêu cầu rút tiền về ngân hàng | NB | `«extend»` UC09.1 | `SellerWalletController` (`POST /seller/wallet/payout`) |
| | UC09.3 | Duyệt / từ chối yêu cầu rút tiền | QTV | `«include»` Đăng nhập | `AdminPayoutController` (`/admin/payouts/{id}/approve\|reject`) |
| **UC10. Thống kê & cấu hình** | UC10.1 | Xem thống kê doanh thu & KPI của shop | NB | `«include»` Đăng nhập | `SellerDashboardController` (`/seller/dashboard`) |
| | UC10.2 | Xem thống kê GMV & hoa hồng toàn sàn | QTV | `«include»` Đăng nhập | `AdminDashboardController` (`/admin/dashboard`) |
| | UC10.3 | Cấu hình tham số hệ thống (hoa hồng, phí ship) | QTV | `«include»` Đăng nhập | `AdminSettingsController` (`/admin/settings`) |

---

## 5. Biểu đồ Use Case tổng quát

### Bản 1 – Biểu đồ Use Case tổng quát (Mermaid):
![Biểu đồ Use Case tổng quát – Bản Mermaid](UseCase_TongQuat_Mermaid.png)

### Bản 2 – Biểu đồ Use Case tổng quát (PlantUML chuẩn UML):
![Biểu đồ Use Case tổng quát – Bản PlantUML](UseCase_TongQuat_PlantUML_Stickman.png)
