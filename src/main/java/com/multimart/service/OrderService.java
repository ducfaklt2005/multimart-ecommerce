package com.multimart.service;

import com.multimart.exception.BusinessException;
import com.multimart.exception.NotFoundException;
import com.multimart.model.*;
import com.multimart.model.enums.*;
import com.multimart.repository.OrderRepository;
import com.multimart.repository.ProductRepository;
import com.multimart.repository.ShopRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Vòng đời đơn hàng: PENDING -> CONFIRMED -> SHIPPING -> DELIVERED -> COMPLETED, hoặc CANCELLED.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private static final String SYSTEM = "Hệ thống";

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ShopRepository shopRepository;
    private final WalletService walletService;
    private final CustomerWalletService customerWalletService;
    private final VoucherService voucherService;
    private final CartService cartService;
    private final NotificationService notificationService;

    // ===================== Khách hàng =====================

    @Transactional(readOnly = true)
    public Page<Order> pageForCustomer(User user, OrderStatus status, Pageable pageable) {
        return orderRepository.findByCustomer(user, status, pageable);
    }

    @Transactional(readOnly = true)
    public Order getForCustomer(String code, User user) {
        return orderRepository.findByCodeAndCustomer(code, user).orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
    }

    @Transactional(readOnly = true)
    public List<Order> groupForCustomer(String group, User user) {
        List<Order> orders = orderRepository.findByCheckoutGroupAndCustomerOrderByIdAsc(group, user);
        if (orders.isEmpty()) throw new NotFoundException("Không tìm thấy đơn hàng");
        return orders;
    }

    @Transactional(readOnly = true)
    public Map<OrderStatus, Long> customerStatusCounts(User user) {
        return orderRepository.findByCustomer(user, null, Pageable.unpaged()).getContent().stream()
                .collect(Collectors.groupingBy(Order::getStatus, Collectors.counting()));
    }

    @Transactional
    public void cancelByCustomer(String code, User user, String reason) {
        Order order = getForCustomer(code, user);
        if (!order.canCustomerCancel()) throw new BusinessException("Đơn hàng đã được xác nhận, không thể hủy. Vui lòng liên hệ shop.");
        cancel(order, reason, user.getFullName(), "CUSTOMER");
        notifyCustomer(order, "Đã hủy đơn hàng #" + order.getCode(),
                "Đơn hàng #" + order.getCode() + " đã được hủy thành công."
                        + (order.getPaymentStatus() == PaymentStatus.REFUNDED ? " Tiền đã được hoàn 100% về Ví MultiMart của bạn." : ""));
        notificationService.notify(order.getShop().getOwner(), NotificationType.ORDER, "Đơn #" + order.getCode() + " đã bị hủy",
                "Khách hàng " + user.getFullName() + " đã hủy đơn" + (reason == null || reason.isBlank() ? "." : ": " + reason),
                "/seller/orders/" + order.getCode());
    }

    @Transactional
    public void confirmReceived(String code, User user) {
        Order order = getForCustomer(code, user);
        if (!order.canComplete()) throw new BusinessException("Đơn hàng chưa ở trạng thái đã giao");
        complete(order, user.getFullName());
    }

    /** Thanh toán trực tuyến qua mã QR VietPay cho toàn bộ đơn trong một lần đặt hàng. */
    @Transactional
    public List<Order> payGroup(String group, User user) {
        List<Order> orders = groupForCustomer(group, user);
        List<Order> awaiting = orders.stream().filter(Order::isAwaitingOnlinePayment).toList();
        if (awaiting.isEmpty()) throw new BusinessException("Không có đơn hàng nào đang chờ thanh toán");
        LocalDateTime now = LocalDateTime.now();
        for (Order o : awaiting) {
            o.setPaymentStatus(PaymentStatus.PAID);
            o.setPaidAt(now);
            o.addHistory(OrderStatus.PENDING, "Đã thanh toán trực tuyến qua mã QR VietPay thành công", user.getFullName());
            notificationService.notify(o.getShop().getOwner(), NotificationType.ORDER, "Đơn #" + o.getCode() + " đã thanh toán QR VietPay",
                    "Khách hàng đã thanh toán " + money(o.getTotal()) + " qua VietPay QR, vui lòng xác nhận đơn.", "/seller/orders/" + o.getCode());
        }
        notificationService.notify(user, NotificationType.ORDER, "Thanh toán QR VietPay thành công",
                "Bạn đã thanh toán thành công " + awaiting.size() + " đơn hàng qua cổng VietPay QR.", "/orders");
        return awaiting;
    }

    @Transactional
    public void cancelGroupPayment(String group, User user) {
        int cancelledCount = 0;
        for (Order o : groupForCustomer(group, user)) {
            if (o.isAwaitingOnlinePayment()) {
                cancel(o, "Khách hàng hủy thanh toán mã QR VietPay", user.getFullName(), "CUSTOMER");
                cancelledCount++;
                notificationService.notify(o.getShop().getOwner(), NotificationType.ORDER, "Đơn #" + o.getCode() + " đã bị hủy",
                        "Khách hàng " + user.getFullName() + " đã hủy thanh toán QR VietPay.", "/seller/orders/" + o.getCode());
            }
        }
        if (cancelledCount > 0) {
            notificationService.notify(user, NotificationType.ORDER, "Đã hủy thanh toán QR VietPay",
                    "Các đơn hàng chờ thanh toán QR đã được hủy và hoàn lại tồn kho.", "/orders");
        }
    }

    /** Mua lại: thêm các sản phẩm còn bán của đơn vào giỏ. @return số sản phẩm thêm được. */
    @Transactional
    public int reorder(String code, User user) {
        Order order = getForCustomer(code, user);
        int added = 0;
        for (OrderItem item : order.getItems()) {
            if (item.getProduct() == null) continue;
            try {
                cartService.add(user, item.getProduct().getId(), item.getQuantity());
                added++;
            } catch (BusinessException ignored) {
                // sản phẩm ngừng bán / hết hàng: bỏ qua
            }
        }
        return added;
    }

    // ===================== Người bán =====================

    @Transactional(readOnly = true)
    public Page<Order> pageForShop(Shop shop, OrderStatus status, String keyword, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return orderRepository.findByShop(shop, status, kw, pageable);
    }

    @Transactional(readOnly = true)
    public Order getForShop(String code, Shop shop) {
        return orderRepository.findByCodeAndShop(code, shop).orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
    }

    @Transactional(readOnly = true)
    public Map<OrderStatus, Long> shopStatusCounts(Shop shop) {
        Map<OrderStatus, Long> map = new java.util.EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) map.put(s, orderRepository.countByShopAndStatus(shop, s));
        return map;
    }

    @Transactional
    public void confirm(String code, Shop shop) {
        Order order = getForShop(code, shop);
        if (!order.canConfirm()) throw new BusinessException("Đơn hàng không ở trạng thái chờ xác nhận");
        if ((order.getPaymentMethod() == PaymentMethod.ONLINE || order.getPaymentMethod() == PaymentMethod.WALLET) && !order.isPaid()) {
            throw new BusinessException("Khách hàng chưa hoàn tất thanh toán, chưa thể xác nhận");
        }
        order.setStatus(OrderStatus.CONFIRMED);
        order.setConfirmedAt(LocalDateTime.now());
        order.addHistory(OrderStatus.CONFIRMED, "Shop đã xác nhận đơn hàng", shop.getName());
        notifyCustomer(order, "Đơn #" + order.getCode() + " đã được xác nhận", shop.getName() + " đã xác nhận và đang chuẩn bị hàng.");
    }

    @Transactional
    public void ship(String code, Shop shop) {
        Order order = getForShop(code, shop);
        if (!order.canShip()) throw new BusinessException("Đơn hàng chưa được xác nhận");
        order.setStatus(OrderStatus.SHIPPING);
        order.setShippedAt(LocalDateTime.now());
        order.addHistory(OrderStatus.SHIPPING, "Đơn hàng đã được bàn giao cho đơn vị vận chuyển", shop.getName());
        notifyCustomer(order, "Đơn #" + order.getCode() + " đang giao", "Đơn hàng đang trên đường giao đến bạn.");
    }

    @Transactional
    public void deliver(String code, Shop shop) {
        Order order = getForShop(code, shop);
        if (!order.canDeliver()) throw new BusinessException("Đơn hàng chưa ở trạng thái đang giao");
        order.setStatus(OrderStatus.DELIVERED);
        order.setDeliveredAt(LocalDateTime.now());
        if (order.getPaymentMethod() == PaymentMethod.COD && !order.isPaid()) {
            order.setPaymentStatus(PaymentStatus.PAID);
            order.setPaidAt(LocalDateTime.now());
        }
        order.addHistory(OrderStatus.DELIVERED, "Giao hàng thành công", shop.getName());
        notifyCustomer(order, "Đơn #" + order.getCode() + " đã giao thành công",
                "Vui lòng xác nhận đã nhận hàng và đánh giá sản phẩm nhé!");
    }

    @Transactional
    public void cancelBySeller(String code, Shop shop, String reason) {
        Order order = getForShop(code, shop);
        if (!order.canSellerCancel()) throw new BusinessException("Đơn hàng đã giao cho vận chuyển, không thể hủy");
        cancel(order, reason, shop.getName(), "SELLER");
        notifyCustomer(order, "Đơn #" + order.getCode() + " đã bị hủy",
                shop.getName() + " đã hủy đơn" + (reason == null || reason.isBlank() ? "." : ": " + reason)
                        + (order.getPaymentStatus() == PaymentStatus.REFUNDED ? " Tiền đã được hoàn về Ví MultiMart của bạn." : ""));
    }

    // ===================== Admin =====================

    @Transactional(readOnly = true)
    public Page<Order> adminSearch(OrderStatus status, Long shopId, String keyword, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return orderRepository.adminSearch(status, shopId, kw, pageable);
    }

    @Transactional(readOnly = true)
    public Order getByCode(String code) {
        return orderRepository.findByCode(code).orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
    }

    @Transactional(readOnly = true)
    public Map<OrderStatus, Long> statusCounts() {
        Map<OrderStatus, Long> map = new java.util.EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) map.put(s, orderRepository.countByStatus(s));
        return map;
    }

    @Transactional(readOnly = true)
    public List<Order> recent(int limit) {
        return orderRepository.findRecent(PageRequest.of(0, limit));
    }

    // ===================== Dùng chung =====================

    /** Tự động hoàn thành các đơn đã giao quá số ngày quy định mà khách chưa xác nhận. */
    @Transactional
    public int autoCompleteDelivered(int days) {
        List<Order> orders = orderRepository.findByStatusAndDeliveredAtBefore(OrderStatus.DELIVERED, LocalDateTime.now().minusDays(days));
        for (Order o : orders) complete(o, SYSTEM);
        if (!orders.isEmpty()) log.info("Tự động hoàn thành {} đơn hàng", orders.size());
        return orders.size();
    }

    private void complete(Order order, String actor) {
        order.setStatus(OrderStatus.COMPLETED);
        order.setCompletedAt(LocalDateTime.now());
        if (!order.isPaid()) {
            order.setPaymentStatus(PaymentStatus.PAID);
            order.setPaidAt(LocalDateTime.now());
        }
        order.addHistory(OrderStatus.COMPLETED, SYSTEM.equals(actor)
                ? "Hệ thống tự động xác nhận hoàn thành" : "Khách hàng xác nhận đã nhận hàng", actor);

        Shop shop = order.getShop();
        long qty = 0;
        for (OrderItem item : order.getItems()) {
            qty += item.getQuantity();
            if (item.getProduct() != null) {
                Product p = item.getProduct();
                p.setSoldCount(p.getSoldCount() + item.getQuantity());
                productRepository.save(p);
            }
        }
        shop.setSoldCount(shop.getSoldCount() + qty);
        shopRepository.save(shop);
        walletService.credit(shop, WalletTxType.ORDER_EARNING, order.getSellerEarnings(),
                "Doanh thu đơn hàng #" + order.getCode() + " (đã trừ hoa hồng " + order.getCommissionRate().stripTrailingZeros().toPlainString() + "%)",
                order.getCode());
        notificationService.notify(shop.getOwner(), NotificationType.WALLET, "Đơn #" + order.getCode() + " hoàn thành",
                "Ví của bạn được cộng " + money(order.getSellerEarnings()), "/seller/wallet");
        notifyCustomer(order, "Đơn #" + order.getCode() + " đã hoàn thành", "Cảm ơn bạn đã mua sắm! Hãy để lại đánh giá cho sản phẩm.");
    }

    private void cancel(Order order, String reason, String actor, String cancelledBy) {
        order.setStatus(OrderStatus.CANCELLED);
        order.setCancelledAt(LocalDateTime.now());
        order.setCancelReason(reason == null || reason.isBlank() ? null : reason.trim());
        order.setCancelledBy(cancelledBy);
        if (order.isPaid()) {
            order.setPaymentStatus(PaymentStatus.REFUNDED);
            customerWalletService.refundOrder(order.getCustomer(), order.getTotal(),
                    "Hoàn tiền hủy đơn hàng #" + order.getCode(), order.getCode());
        }
        order.addHistory(OrderStatus.CANCELLED, reason == null || reason.isBlank() ? "Đơn hàng đã bị hủy" : "Hủy đơn: " + reason, actor);
        for (OrderItem item : order.getItems()) {
            if (item.getProduct() != null) {
                Product p = productRepository.findByIdForUpdate(item.getProduct().getId()).orElse(null);
                if (p != null) p.setStock(p.getStock() + item.getQuantity());
            }
        }
        // Trả lại lượt voucher nếu toàn bộ đơn trong cùng lần đặt đều bị hủy
        if (order.getVoucherCode() != null) {
            boolean allCancelled = orderRepository.findByCheckoutGroupAndCustomerOrderByIdAsc(order.getCheckoutGroup(), order.getCustomer())
                    .stream().allMatch(o -> o.getStatus() == OrderStatus.CANCELLED);
            if (allCancelled) voucherService.release(order.getVoucherCode());
        }
    }

    private void notifyCustomer(Order order, String title, String message) {
        notificationService.notify(order.getCustomer(), NotificationType.ORDER, title, message, "/orders/" + order.getCode());
    }

    private static String money(BigDecimal v) {
        return String.format("%,d", v.longValue()).replace(',', '.') + "₫";
    }
}
