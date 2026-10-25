# MultiMart – Standardized API & Endpoint Specification

> Reference specification for MultiMart's **RESTful JSON APIs (`/api/**`)** and **Role-Based Web Endpoints**, designed to standardize frontend–backend and cross-module integration.

---

## 1. Conventions & Security

- **Base URL (Local):** `http://localhost:8080`
- **Authentication:** Stateful HTTP Session (`JSESSIONID`) managed by Spring Security 6 (`POST /login` with `email` and `password`), with optional 7-day `remember-me` cookie.
- **CSRF Protection:** Enabled for all state-changing `POST` requests. For AJAX JSON calls, pass the token from `<meta name="_csrf">` in the `X-CSRF-TOKEN` header.
- **Content-Type:**
  - `/api/**` endpoints accept and return `application/json; charset=UTF-8`.
  - MVC endpoints return HTML views (`text/html`) or `302 Found` redirects with flash attributes.
- **Standard JSON Error Contract (`ApiExceptionHandler`):**

| Exception | HTTP Status | Response Body |
|---|---|---|
| `BusinessException` | `400 Bad Request` | `{"success": false, "message": "<reason>"}` |
| `NotFoundException` | `404 Not Found` | `{"success": false, "message": "<reason>"}` |
| Unauthenticated on protected `/api/**` | `302 Found` | Redirects to `/login` |
| Unauthorized role | `403 Forbidden` | Forwarded to `/403` |

---

## 2. RESTful JSON APIs (`/api/**`)

### 2.1 Search Autocomplete
- **Endpoint:** `GET /api/search/suggest`
- **Access:** Public (`permitAll`)
- **Query Parameters:**
  - `q` (`string`, required, min 2 trimmed chars): Search keyword.
- **Response (`200 OK`):**
```json
{
  "products": [
    {
      "name": "iPhone 15 Pro Max 256GB",
      "slug": "iphone-15-pro-max-256gb",
      "thumbnail": "/images/demo/products/iphone-15-pro-max.jpg",
      "price": "29.990.000₫",
      "shop": "TechZone Store"
    }
  ],
  "shops": [
    {
      "name": "TechZone Store",
      "slug": "techzone-store",
      "logo": "/images/demo/shops/techzone.jpg",
      "initials": "TZ",
      "products": 12
    }
  ]
}
```
> Returns up to 6 active products and 3 active shops; returns empty lists if `q.trim().length() < 2`.

---

### 2.2 Add Item to Cart
- **Endpoint:** `POST /api/cart/add`
- **Access:** Authenticated (`ROLE_CUSTOMER` / `ROLE_SELLER` / `ROLE_ADMIN`)
- **Headers:** `Content-Type: application/json`, `X-CSRF-TOKEN: <token>`
- **Request Body:**
```json
{
  "productId": 101,
  "quantity": 2
}
```
- **Business Validation:**
  - Product and its shop must be `ACTIVE`.
  - User cannot purchase products from their own shop.
  - Cumulative cart quantity must not exceed `product.stock` or `MAX_QTY_PER_ITEM` (`99`).
- **Response (`200 OK`):**
```json
{
  "success": true,
  "message": "Đã thêm vào giỏ hàng",
  "cartCount": 3
}
```
- **Error Responses:** `400 Bad Request` (out of stock / own shop / inactive product), `404 Not Found` (product missing).

---

### 2.3 Get Cart Item Count
- **Endpoint:** `GET /api/cart/count`
- **Access:** Authenticated
- **Response (`200 OK`):**
```json
{
  "cartCount": 3
}
```

---

### 2.4 Toggle Product Wishlist
- **Endpoint:** `POST /api/wishlist/toggle`
- **Access:** Authenticated
- **Request Body:**
```json
{
  "productId": 101
}
```
- **Response (`200 OK`):**
```json
{
  "success": true,
  "wishlisted": true,
  "message": "Đã thêm vào yêu thích"
}
```

---

### 2.5 Toggle Shop Follow
- **Endpoint:** `POST /api/shops/{id}/follow`
- **Access:** Authenticated
- **Path Parameters:** `id` (`Long`) — Target shop ID.
- **Response (`200 OK`):**
```json
{
  "success": true,
  "following": true,
  "followerCount": 42,
  "message": "Đã theo dõi shop"
}
```

---

## 3. Storefront & Buyer Endpoints

### 3.1 Public Catalog & Auth
| Method | Path | Controller | Description |
|---|---|---|---|
| `GET` | `/` | `HomeController` | Homepage (banners, categories, flash sale, vouchers, featured shops/products) |
| `GET` | `/vouchers` | `HomeController` | Public voucher center |
| `GET` | `/about` | `HomeController` | Platform overview page |
| `GET` | `/products` | `ProductController` | Dynamic catalog search & filter (`q`, `category`, `minPrice`, `maxPrice`, `minRating`, `onSale`, `sort`, `page`, `size`) |
| `GET` | `/categories/{slug}` | `ProductController` | Browse products within a parent or child category |
| `GET` | `/products/{slug}` | `ProductController` | Product detail, gallery, shop vouchers, reviews, similar products |
| `GET` | `/shops` | `ShopController` | Active shops directory |
| `GET` | `/shops/{slug}` | `ShopController` | Shop storefront, shop vouchers, shop product catalog |
| `GET` / `POST` | `/login`, `/register` | `AuthController` | User authentication and customer registration |
| `POST` | `/logout` | Spring Security | Invalidate session & clear remember-me cookie |

### 3.2 Cart, Checkout, Payment & Orders (Authenticated)
| Method | Path | Controller | Description |
|---|---|---|---|
| `GET` | `/cart` | `CartController` | View cart grouped by shop with stock warnings |
| `POST` | `/cart/add` | `CartController` | Form-based add to cart |
| `POST` | `/cart/update` | `CartController` | Update cart item quantity (`itemId`, `quantity`) |
| `POST` | `/cart/remove` | `CartController` | Remove a cart item (`itemId`) |
| `POST` | `/cart/clear` | `CartController` | Clear entire cart |
| `GET` | `/checkout` | `CheckoutController` | Checkout preview (addresses, shop split, shipping, voucher calculation) |
| `POST` | `/checkout` | `CheckoutController` | Place multi-shop order (`addressId`, `paymentMethod`, `voucherCode`, per-shop notes) |
| `GET` | `/checkout/success` | `CheckoutController` | Order confirmation summary by `group` |
| `GET` | `/payment/{group}` | `PaymentController` | Simulated VietPay QR payment page for checkout group |
| `POST` | `/payment/{group}/confirm` | `PaymentController` | Confirm simulated QR payment for all orders in group |
| `POST` | `/payment/{group}/cancel` | `PaymentController` | Cancel awaiting QR payment and restore inventory |
| `GET` | `/orders` | `OrderController` | Buyer order list filterable by `OrderStatus` |
| `GET` | `/orders/{code}` | `OrderController` | Order detail and status timeline |
| `POST` | `/orders/{code}/cancel` | `OrderController` | Cancel `PENDING` order (auto-refunds paid orders to wallet) |
| `POST` | `/orders/{code}/received` | `OrderController` | Confirm receipt on `DELIVERED` order (triggers settlement) |
| `POST` | `/orders/{code}/reorder` | `OrderController` | Re-add available items from order back to cart |
| `GET` / `POST` | `/orders/{code}/review` | `OrderController` | Submit verified rating & review for completed order items |

### 3.3 Buyer Account, Wallet & Notifications (Authenticated)
| Method | Path | Controller | Description |
|---|---|---|---|
| `GET` | `/account` | `AccountController` | Profile overview |
| `POST` | `/account/profile` | `AccountController` | Update profile info & avatar |
| `POST` | `/account/password` | `AccountController` | Change password |
| `GET` / `POST` | `/account/addresses` | `AccountController` | View / create shipping addresses |
| `POST` | `/account/addresses/{id}/default` | `AccountController` | Set default shipping address |
| `POST` | `/account/addresses/{id}/delete` | `AccountController` | Delete shipping address |
| `GET` | `/account/wallet` | `AccountController` | View MultiMart customer wallet balance & transaction ledger |
| `POST` | `/account/wallet/topup` | `AccountController` | Top up wallet (`10,000₫` – `100,000,000₫`) |
| `GET` / `POST` | `/account/wishlist`, `/account/wishlist/{productId}/remove` | `AccountController` | Manage saved wishlist |
| `GET` / `POST` | `/account/following`, `/account/following/{shopId}/unfollow` | `AccountController` | Manage followed shops |
| `GET` / `POST` | `/notifications`, `/notifications/{id}`, `/notifications/read-all` | `AccountController` | View and mark notifications as read |
| `GET` / `POST` | `/seller/register` | `SellerRegistrationController` | Submit new shop registration for admin approval |

---

## 4. Seller Center Endpoints (`ROLE_SELLER`)

| Method | Path | Controller | Description |
|---|---|---|---|
| `GET` | `/seller`, `/seller/dashboard` | `SellerDashboardController` | Shop KPIs, 14-day/12-month revenue charts, order status breakdown, top products |
| `GET` / `POST` | `/seller/products`, `/seller/products/new`, `/seller/products/{id}/edit`, `/seller/products/{id}` | `SellerProductController` | List, create, and update shop products |
| `POST` | `/seller/products/{id}/toggle`, `/{id}/delete`, `/{id}/stock` | `SellerProductController` | Hide/show, delete, or quick-update inventory |
| `POST` | `/seller/products/{id}/images/{imageId}/delete`, `.../thumbnail` | `SellerProductController` | Delete product image or set primary thumbnail |
| `GET` | `/seller/orders`, `/seller/orders/{code}`, `/seller/orders/{code}/invoice` | `SellerOrderController` | List shop orders, inspect details, print invoice |
| `POST` | `/seller/orders/{code}/confirm`, `/ship`, `/deliver`, `/cancel` | `SellerOrderController` | Advance or cancel shop order lifecycle |
| `GET` / `POST` | `/seller/vouchers/**` | `SellerVoucherController` | Full CRUD and toggle for shop-scoped vouchers |
| `GET` / `POST` | `/seller/reviews`, `/seller/reviews/{id}/reply` | `SellerReviewController` | View customer reviews and post shop replies |
| `GET` / `POST` | `/seller/wallet`, `/seller/wallet/payout` | `SellerWalletController` | View wallet ledger and submit bank payout request |
| `GET` / `POST` | `/seller/shop` | `SellerShopController` | Update shop branding, contact, and bank account details |

---

## 5. Admin Portal Endpoints (`ROLE_ADMIN`)

| Method | Path | Controller | Description |
|---|---|---|---|
| `GET` | `/admin`, `/admin/dashboard` | `AdminDashboardController` | Platform GMV, commission revenue, top shops & products |
| `GET` / `POST` | `/admin/shops`, `/{id}`, `/{id}/approve`, `/reject`, `/suspend`, `/activate` | `AdminShopController` | Shop lifecycle governance and seller role provisioning |
| `GET` / `POST` | `/admin/users`, `/{id}`, `/{id}/enabled`, `/{id}/roles` | `AdminUserController` | Account lock/unlock and role management |
| `GET` / `POST` | `/admin/categories`, `/{id}/edit`, `/{id}/delete` | `AdminCategoryController` | 2-level category hierarchy management |
| `GET` / `POST` | `/admin/products`, `/{id}/ban`, `/{id}/unban` | `AdminProductController` | Content moderation for violating listings |
| `GET` | `/admin/orders`, `/admin/orders/{code}` | `AdminOrderController` | Platform-wide order audit and inspection |
| `GET` / `POST` | `/admin/vouchers/**` | `AdminVoucherController` | Platform-wide voucher management |
| `GET` / `POST` | `/admin/banners`, `/{id}/edit`, `/{id}/delete` | `AdminBannerController` | Homepage promotional banner management |
| `GET` / `POST` | `/admin/payouts`, `/{id}/approve`, `/{id}/reject` | `AdminPayoutController` | Seller withdrawal review (auto-refunds shop wallet on reject) |
| `GET` / `POST` | `/admin/settings` | `AdminSettingsController` | Configure commission rate, shipping fee, freeship threshold |

---

## 6. Operations & Health Endpoints

| Method | Path | Access | Description |
|---|---|---|---|
| `GET` | `/actuator/health` | Public | Spring Boot Actuator liveness/health status (`{"status":"UP"}`) |
| `GET` | `/actuator/info` | Public | Application metadata |
