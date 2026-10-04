package com.multimart.service;

import com.multimart.dto.CheckoutForm;
import com.multimart.dto.CheckoutPreview;
import com.multimart.exception.BusinessException;
import com.multimart.model.*;
import com.multimart.model.enums.NotificationType;
import com.multimart.model.enums.OrderStatus;
import com.multimart.model.enums.PaymentMethod;
import com.multimart.model.enums.PaymentStatus;
import com.multimart.repository.OrderRepository;
import com.multimart.repository.ProductRepository;
import com.multimart.util.CodeGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tính tiền trang thanh toán và tạo đơn hàng (tách đơn theo từng shop).
 */
@Service
@RequiredArgsConstructor
public class CheckoutService {

    private final CartService cartService;
    private final VoucherService voucherService;
    private final SettingService settingService;
    private final AddressService addressService;
    private final NotificationService notificationService;
    private final CustomerWalletService customerWalletService;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    /**
     * Tính toán tổng tiền theo từng shop, phí ship, giảm giá voucher.
     *
     * @throws BusinessException nếu giỏ hàng trống hoặc có sản phẩm không khả dụng
     */
    @Transactional(readOnly = true)
    public CheckoutPreview preview(User user, String voucherCode) {
        List<CartItem> items = cartService.items(user);
        if (items.isEmpty()) throw new BusinessException("Giỏ hàng của bạn đang trống");

        Map<Shop, List<CartItem>> byShop = new LinkedHashMap<>();
        for (CartItem item : items) {
            Product p = item.getProduct();
            if (!p.isActive() || !p.getShop().isActive()) {
                throw new BusinessException("Sản phẩm \"" + p.getName() + "\" hiện không còn được bán, vui lòng xóa khỏi giỏ hàng");
            }
            if (item.getQuantity() > p.getStock()) {
                throw new BusinessException("Sản phẩm \"" + p.getName() + "\" chỉ còn " + p.getStock() + " trong kho");
            }
            byShop.computeIfAbsent(p.getShop(), s -> new ArrayList<>()).add(item);
        }

        Map<Shop, BigDecimal> subtotalByShop = new LinkedHashMap<>();
        byShop.forEach((shop, list) -> subtotalByShop.put(shop,
                list.stream().map(CartItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add)));
        BigDecimal grandSubtotal = subtotalByShop.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);

        // Voucher
        Voucher voucher = null;
        String voucherMessage = null;
        boolean applied = false;
        Map<Shop, BigDecimal> discountByShop = new LinkedHashMap<>();
        if (voucherCode != null && !voucherCode.isBlank()) {
            try {
                voucher = voucherService.validate(voucherCode, user, subtotalByShop);
                if (voucher.isPlatform()) {
                    BigDecimal total = voucher.computeDiscount(grandSubtotal);
                    allocate(total, subtotalByShop, discountByShop);
                } else {
                    for (Shop shop : subtotalByShop.keySet()) {
                        if (shop.getId().equals(voucher.getShop().getId())) {
                            discountByShop.put(shop, voucher.computeDiscount(subtotalByShop.get(shop)));
                        }
                    }
                }
                applied = true;
                voucherMessage = "Áp dụng mã " + voucher.getCode() + " thành công";
            } catch (BusinessException e) {
                voucher = null;
                voucherMessage = e.getMessage();
            }
        }

        BigDecimal shippingFee = settingService.getShippingFee();
        BigDecimal freeShipThreshold = settingService.getFreeShipThreshold();
        List<CheckoutPreview.Group> groups = new ArrayList<>();
        BigDecimal shippingTotal = BigDecimal.ZERO;
        BigDecimal discountTotal = BigDecimal.ZERO;
        BigDecimal grandTotal = BigDecimal.ZERO;
        for (Map.Entry<Shop, List<CartItem>> e : byShop.entrySet()) {
            Shop shop = e.getKey();
            BigDecimal subtotal = subtotalByShop.get(shop);
            boolean freeShip = freeShipThreshold.signum() > 0 && subtotal.compareTo(freeShipThreshold) >= 0;
            BigDecimal ship = freeShip ? BigDecimal.ZERO : shippingFee;
            BigDecimal discount = discountByShop.getOrDefault(shop, BigDecimal.ZERO);
            BigDecimal total = subtotal.add(ship).subtract(discount).max(BigDecimal.ZERO);
            groups.add(new CheckoutPreview.Group(shop, e.getValue(), subtotal, ship, discount, total, freeShip));
            shippingTotal = shippingTotal.add(ship);
            discountTotal = discountTotal.add(discount);
            grandTotal = grandTotal.add(total);
        }
        return new CheckoutPreview(groups, grandSubtotal, shippingTotal, discountTotal, grandTotal,
                voucher, voucherMessage, applied);
    }

    /** Phân bổ giảm giá toàn sàn cho từng shop theo tỷ lệ tiền hàng; shop cuối nhận phần dư. */
    private void allocate(BigDecimal total, Map<Shop, BigDecimal> subtotalByShop, Map<Shop, BigDecimal> out) {
        BigDecimal grand = subtotalByShop.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (grand.signum() == 0 || total.signum() == 0) return;
        BigDecimal allocated = BigDecimal.ZERO;
        List<Shop> shops = new ArrayList<>(subtotalByShop.keySet());
        for (int i = 0; i < shops.size(); i++) {
            Shop shop = shops.get(i);
            BigDecimal part;
            if (i == shops.size() - 1) {
                part = total.subtract(allocated);
            } else {
                part = total.multiply(subtotalByShop.get(shop)).divide(grand, 0, RoundingMode.DOWN);
            }
            part = part.min(subtotalByShop.get(shop));
            out.put(shop, part);
            allocated = allocated.add(part);
        }
    }

    /**
     * Tạo đơn hàng từ giỏ: mỗi shop một đơn, trừ tồn kho (khóa bi quan), ghi lịch sử trạng thái, gửi thông báo.
     */
    @Transactional
    public List<Order> placeOrder(User user, CheckoutForm form) {
        CheckoutPreview preview = preview(user, form.getVoucherCode());
        if (form.getVoucherCode() != null && !form.getVoucherCode().isBlank() && !preview.voucherApplied()) {
            throw new BusinessException(preview.voucherMessage());
        }
        Address address = addressService.get(form.getAddressId(), user);
        PaymentMethod paymentMethod = form.getPaymentMethod() == null ? PaymentMethod.COD : form.getPaymentMethod();
        if (paymentMethod == PaymentMethod.WALLET && user.getWalletBalance().compareTo(preview.grandTotal()) < 0) {
            throw new BusinessException("Số dư Ví MultiMart không đủ (" + money(user.getWalletBalance())
                    + " / cần " + money(preview.grandTotal()) + "). Vui lòng nạp thêm tiền vào ví hoặc chọn phương thức khác.");
        }
        BigDecimal commissionRate = settingService.getCommissionRate();
        String group = CodeGenerator.checkoutGroup();
        List<Order> orders = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (CheckoutPreview.Group g : preview.groups()) {
            Order order = new Order();
            order.setCode(uniqueCode());
            order.setCheckoutGroup(group);
            order.setCustomer(user);
            order.setShop(g.shop());
            order.setStatus(OrderStatus.PENDING);
            order.setPaymentMethod(paymentMethod);
            if (paymentMethod == PaymentMethod.WALLET) {
                order.setPaymentStatus(PaymentStatus.PAID);
                order.setPaidAt(now);
            } else {
                order.setPaymentStatus(PaymentStatus.UNPAID);
            }
            order.setSubtotal(g.subtotal());
            order.setShippingFee(g.shippingFee());
            order.setDiscount(g.discount());
            order.setTotal(g.total());
            order.setVoucherCode(preview.voucherApplied() && g.discount().signum() > 0 ? preview.voucher().getCode() : null);
            String note = form.getNotes() == null ? null : form.getNotes().get(g.shop().getId());
            order.setNote(note == null || note.isBlank() ? null : note.trim());
            order.setRecipientName(address.getRecipientName());
            order.setPhone(address.getPhone());
            order.setShippingAddress(address.getFullAddress());
            order.setCommissionRate(commissionRate);
            BigDecimal net = g.subtotal().subtract(g.discount()).max(BigDecimal.ZERO);
            BigDecimal commission = net.multiply(commissionRate).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
            order.setCommissionAmount(commission);
            order.setSellerEarnings(net.subtract(commission));

            for (CartItem ci : g.items()) {
                Product locked = productRepository.findByIdForUpdate(ci.getProduct().getId())
                        .orElseThrow(() -> new BusinessException("Sản phẩm không tồn tại"));
                if (locked.getStock() < ci.getQuantity()) {
                    throw new BusinessException("Sản phẩm \"" + locked.getName() + "\" chỉ còn " + locked.getStock() + " trong kho");
                }
                locked.setStock(locked.getStock() - ci.getQuantity());

                OrderItem oi = new OrderItem();
                oi.setProduct(locked);
                oi.setProductName(locked.getName());
                oi.setProductSlug(locked.getSlug());
                oi.setProductThumbnail(locked.getThumbnail());
                oi.setUnitPrice(locked.getEffectivePrice());
                oi.setQuantity(ci.getQuantity());
                oi.setLineTotal(locked.getEffectivePrice().multiply(BigDecimal.valueOf(ci.getQuantity())));
                order.addItem(oi);
            }
            if (paymentMethod == PaymentMethod.ONLINE) {
                order.addHistory(OrderStatus.PENDING, "Đơn hàng được tạo, chờ quét mã QR VietPay thanh toán", user.getFullName());
            } else if (paymentMethod == PaymentMethod.WALLET) {
                order.addHistory(OrderStatus.PENDING, "Đơn hàng được tạo và đã thanh toán qua Ví MultiMart", user.getFullName());
            } else {
                order.addHistory(OrderStatus.PENDING, "Đơn hàng được tạo (Thanh toán tiền mặt khi nhận hàng)", user.getFullName());
            }
            Order savedOrder = orderRepository.save(order);
            if (paymentMethod == PaymentMethod.WALLET && savedOrder.getTotal().signum() > 0) {
                customerWalletService.payOrder(user, savedOrder.getTotal(),
                        "Thanh toán đơn hàng #" + savedOrder.getCode() + " tại " + g.shop().getName(),
                        savedOrder.getCode());
            }
            orders.add(savedOrder);
        }

        if (preview.voucherApplied()) voucherService.consume(preview.voucher());
        cartService.clear(user);

        for (Order o : orders) {
            notificationService.notify(o.getShop().getOwner(), NotificationType.ORDER, "Đơn hàng mới #" + o.getCode(),
                    user.getFullName() + " vừa đặt " + o.getItemCount() + " sản phẩm, tổng " + money(o.getTotal()),
                    "/seller/orders/" + o.getCode());
        }
        notificationService.notify(user, NotificationType.ORDER, "Đặt hàng thành công",
                "Bạn đã tạo " + orders.size() + " đơn hàng, tổng " + money(preview.grandTotal())
                        + (paymentMethod == PaymentMethod.ONLINE ? ". Vui lòng quét mã QR VietPay để hoàn tất thanh toán."
                        : (paymentMethod == PaymentMethod.WALLET ? " (Đã thanh toán bằng Ví MultiMart)." : ".")),
                "/orders");
        return orders;
    }

    private String uniqueCode() {
        String code;
        do {
            code = CodeGenerator.orderCode();
        } while (orderRepository.findByCode(code).isPresent());
        return code;
    }

    private static String money(BigDecimal v) {
        return String.format("%,d", v.longValue()).replace(',', '.') + "₫";
    }
}
