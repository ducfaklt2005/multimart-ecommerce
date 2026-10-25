# MultiMart – System Analysis, Architecture & Business Logic Documentation

> Standardized technical specification for the **MultiMart** multi-vendor e-commerce platform built with **Java 21, Spring Boot 3.5, Spring Security 6, Spring Data JPA, and MySQL 8**.

---

## 1. System Architecture Overview

MultiMart follows a **Layered Monolithic Architecture** combining **Spring MVC (Server-Side Rendering with Thymeleaf)** and **RESTful AJAX APIs** for interactive storefront workflows.

| Layer | Package | Responsibilities |
|---|---|---|
| **Presentation & REST API** | `com.multimart.web.*`, `com.multimart.api` | Role-segregated MVC controllers (`store`, `seller`, `admin`) and JSON REST endpoints (`/api/**`) |
| **Security & Access Control** | `com.multimart.config.SecurityConfig`, `com.multimart.security` | Session-based authentication (BCrypt, Remember-Me, CSRF), URL/method RBAC, live `PrincipalRefreshFilter` |
| **Business Logic** | `com.multimart.service` | Transactional domain services: catalog, cart, checkout order splitting, order lifecycle, vouchers, dual wallets, reviews, scheduled jobs |
| **Data Access** | `com.multimart.repository`, `com.multimart.repository.spec` | Spring Data JPA repositories, dynamic `Specification` filtering, pessimistic row-level locking |
| **Domain & Persistence** | `com.multimart.model`, `docs/database.sql` | 20 normalized relational tables (3NF) mapped via Hibernate 6 / MySQL 8 (`utf8mb4`) |

### UML Architecture Artifacts
- **Hierarchical Functional Tree (BPC):** [`docs/diagrams/BPC_MultiMart.png`](diagrams/BPC_MultiMart.png) ([PlantUML](diagrams/bpc.puml))
- **Overall Use Case Diagram:** [`docs/diagrams/UseCase_TongQuat_MultiMart.png`](diagrams/UseCase_TongQuat_MultiMart.png) ([PlantUML](diagrams/usecase-tong-quat.puml))
- **Entity-Relationship Diagram (ERD):** [`docs/diagrams/MultiMart_ERD_Chuan.png`](diagrams/MultiMart_ERD_Chuan.png) ([PlantUML](diagrams/MultiMart_ERD_Chuan.puml), [Draw.io](diagrams/MultiMart_ERD.drawio))
- **Class Diagrams (Domain & Layered):** [`docs/diagrams/class-diagrams/`](diagrams/class-diagrams/)
- **Activity Workflows (AD01–AD12):** [`docs/diagrams/activity-diagrams/`](diagrams/activity-diagrams/)
- **Sequence, State, Component & Deployment Diagrams:** [`docs/diagrams/uml-extra/`](diagrams/uml-extra/)
- **Use Case & Actor Analysis Report:** [`docs/diagrams/Bao_cao_UseCase_Actor.md`](diagrams/Bao_cao_UseCase_Actor.md)

---

## 2. Actors & Role-Based Access Control (RBAC)

Actor inheritance chain: **`Seller` ──▷ `Customer (Buyer)` ──▷ `Guest`**, alongside an independent **`Administrator`** role.

| Actor | Spring Role | Key Capabilities | Protected Route Prefix |
|---|---|---|---|
| **Guest** | Anonymous | Browse home, categories, products, shops, vouchers; autocomplete search; register & login | `/`, `/products/**`, `/categories/**`, `/shops/**`, `/api/search/**` |
| **Buyer (Customer)** | `ROLE_CUSTOMER` | Manage profile, addresses, wishlist, shop follows, customer wallet top-up, cart, multi-shop checkout, order tracking, cancellation, reviews, seller application | `/cart/**`, `/checkout/**`, `/orders/**`, `/payment/**`, `/account/**`, `/notifications/**`, `/seller/register`, `/api/**` |
| **Seller** | `ROLE_SELLER` + Active `Shop` | Manage shop products/images/stock, process shop orders & print invoices, issue shop vouchers, reply to reviews, view revenue analytics & shop wallet, request payouts | `/seller/**` |
| **Administrator** | `ROLE_ADMIN` | Platform GMV/commission dashboard, approve/reject/suspend shops, manage users/roles, 2-level categories, moderate products, issue platform vouchers & banners, approve/reject seller payouts, configure platform settings | `/admin/**` |

> **Live Role Refresh (`PrincipalRefreshFilter`):** When an administrator approves a seller's shop and assigns `ROLE_SELLER`, the filter refreshes the authenticated user's authorities from the database on the next request—eliminating the need to re-login.

---

## 3. Hierarchical Functional Tree (10 Modules / 40 Sub-functions)

1. **Account Management:** Registration, Login/Logout, Profile & Password, Address Book (34 VN provinces/cities), Notifications, Admin User Management.
2. **Product Discovery:** Home & Flash Sale, Search & Multi-Faceted Filtering + Autocomplete, Product Detail, Shop Profile, Wishlist, Shop Following.
3. **Product Catalog Management:** Seller Product CRUD, Multi-Image & Quick Stock Update, 2-Level Category Management, Product Moderation (Ban/Unban).
4. **Shop Management:** Seller Registration, Shop Profile & Bank Settings, Shop Approval/Rejection, Shop Suspension/Activation.
5. **Shopping & Checkout:** Persistent DB Cart (grouped by shop), Multi-Shop Checkout & Order Splitting, Shop/Platform Voucher Application, Multi-Method Payment (COD, MultiMart Wallet, VietPay QR).
6. **Order Management:** Buyer Order Tracking, Cancel / Confirm Receipt / Reorder, Seller Order Processing, Invoice Printing, Admin Platform Order Monitoring.
7. **Review & Rating:** Verified Buyer Product Reviews (completed orders only), Seller Review Replies & Rating Aggregation.
8. **Promotions:** Shop Vouchers, Platform Vouchers, Homepage Banners.
9. **Wallet & Payouts:** Customer Wallet (Top-up, Payment, Refund), Seller Revenue Wallet & Transaction History, Payout Request & Admin Approval/Rejection.
10. **Analytics & Configuration:** Seller Revenue & Order Analytics, Admin GMV & Commission Analytics, System Settings (`commission_rate`, `shipping_fee`, `free_ship_threshold`).

---

## 4. Relational Database Schema (MySQL 8 – 3NF)

The full DDL and seed script is maintained in [`docs/database.sql`](database.sql). Core entity groups:

- **Identity & Access:** `users`, `user_roles`, `addresses`, `notifications`
- **Catalog & Storefront:** `shops`, `categories` (self-referencing 2-level hierarchy), `products`, `product_images`, `banners`
- **Customer Engagement:** `wishlist_items`, `shop_follows`, `reviews`
- **Cart & Order Processing:** `cart_items`, `orders`, `order_items`, `order_status_history`
- **Promotions & Finance:** `vouchers`, `wallet_transactions` (seller wallet), `customer_wallet_transactions` (buyer wallet), `payouts`, `system_settings`

Key indexing & integrity rules:
- Unique constraints on `users.email`, `shops.slug`, `categories.slug`, `products.slug`, `orders.code`, `vouchers.code`, and composite `(user_id, product_id)` on `cart_items` & `wishlist_items`.
- Monetary values stored as `DECIMAL(15, 2)` / `DECIMAL(12, 2)` to avoid floating-point rounding drift.
- Order snapshots (`product_name`, `product_image`, `unit_price`, shipping address fields) are copied into `orders` and `order_items` at checkout time so historical orders remain immutable even if products or addresses later change.

---

## 5. Core System Logic & Workflows

### 5.1 Multi-Shop Order Splitting (`CheckoutService`)
1. Cart items are validated (product active, shop active, `quantity <= stock`) and grouped by `Shop`.
2. A shared `checkoutGroup` identifier links all orders placed in the same checkout transaction.
3. Each shop becomes an independent `Order` record with its own shipping fee, discount, commission, and fulfillment lifecycle.
4. **Shipping Fee:** Calculated per shop; waived (`0 VND`) when `shopSubtotal >= free_ship_threshold`.

### 5.2 Concurrency-Safe Stock Deduction
- During `placeOrder`, products are loaded using a **pessimistic write lock** (`@Lock(LockModeType.PESSIMISTIC_WRITE)` / `SELECT ... FOR UPDATE`) to prevent overselling under concurrent checkouts.
- Stock is decremented immediately on order creation and automatically restored if the order is cancelled before shipment.

### 5.3 Voucher Validation & Proportional Allocation (`VoucherService` & `CheckoutService`)
- Validates active status, validity window (`startAt`..`endAt`), total usage limit (`usedCount < usageLimit`), per-customer limit (`perUserLimit`), and minimum order amount (`minOrderAmount`).
- **Shop Voucher:** Applies only to the issuing shop's order subtotal.
- **Platform Voucher:** Computes total discount on `grandSubtotal` and allocates it proportionally across each shop's order based on `shopSubtotal / grandSubtotal`, assigning any rounding remainder to the last shop so totals match to the exact VND.

### 5.4 Payment Methods & Dual Wallet Accounting
| Method | Enum | Checkout Behavior | Cancellation Refund Rule |
|---|---|---|---|
| Cash on Delivery | `COD` | `PaymentStatus.UNPAID`, enters `PENDING` immediately | No monetary refund; stock & voucher restored |
| MultiMart Wallet | `WALLET` | Atomically deducts `users.wallet_balance`, logs `CustomerWalletTxType.PAYMENT`, marks `PaymentStatus.PAID` | 100% refunded to `users.wallet_balance` (`CustomerWalletTxType.REFUND`) |
| VietPay QR (Simulated) | `ONLINE` | Created as `UNPAID` awaiting `/payment/{group}/confirm` | If paid before cancel, 100% refunded to customer wallet (`PaymentStatus.REFUNDED`) |

### 5.5 Order Lifecycle & Seller Settlement (`OrderService` & `OrderAutoCompleteJob`)
```text
PENDING ──► CONFIRMED ──► SHIPPING ──► DELIVERED ──► COMPLETED
   │            │
   └──► CANCELLED ◄──┘ (Seller can cancel in PENDING/CONFIRMED; Buyer in PENDING only)
```
- Every transition appends an audit entry in `order_status_history` with actor name and timestamp.
- **Auto-Completion Job:** `@Scheduled` task (`OrderAutoCompleteJob`) automatically completes `DELIVERED` orders after 7 days if the buyer has not confirmed receipt.
- **Commission & Seller Wallet Credit:** On transition to `COMPLETED`:
  - `commission = (subtotal - discount) * commissionRate`
  - `sellerNet = (subtotal - discount) - commission`
  - `shops.wallet_balance` is credited with `sellerNet` and recorded in `wallet_transactions` (`ORDER_INCOME`).
- **Seller Payouts:** Requesting a payout immediately deducts `shops.wallet_balance` (`PAYOUT_REQUEST`). If an administrator rejects the request, the full amount is refunded back to the shop wallet (`PAYOUT_REFUND`).
