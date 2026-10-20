package com.multimart.service;

import com.multimart.dto.CheckoutForm;
import com.multimart.dto.CheckoutPreview;
import com.multimart.exception.BusinessException;
import com.multimart.model.*;
import com.multimart.model.enums.*;
import com.multimart.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Kiểm thử tích hợp luồng mua hàng: giỏ hàng nhiều shop -> voucher toàn sàn -> tách đơn -> trừ kho
 * -> shop xử lý đơn -> khách xác nhận -> cộng ví shop (đã trừ hoa hồng).
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CheckoutFlowIntegrationTest {

    @Autowired UserRepository userRepository;
    @Autowired ShopRepository shopRepository;
    @Autowired CategoryRepository categoryRepository;
    @Autowired ProductRepository productRepository;
    @Autowired AddressRepository addressRepository;
    @Autowired VoucherRepository voucherRepository;
    @Autowired OrderRepository orderRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired CartService cartService;
    @Autowired CheckoutService checkoutService;
    @Autowired OrderService orderService;
    @Autowired SettingService settingService;

    private User customer;
    private Shop shopA;
    private Shop shopB;
    private Product laptop;
    private Product book;
    private Address address;

    @BeforeEach
    void setUp() {
        settingService.set(SettingService.COMMISSION_RATE, "5");
        settingService.set(SettingService.SHIPPING_FEE, "30000");
        settingService.set(SettingService.FREE_SHIP_THRESHOLD, "500000");

        customer = user("customer@test.vn", "Khách Test", Role.CUSTOMER);
        shopA = shop(user("a@test.vn", "Chủ A", Role.SELLER, Role.CUSTOMER), "Shop A");
        shopB = shop(user("b@test.vn", "Chủ B", Role.SELLER, Role.CUSTOMER), "Shop B");

        Category cat = new Category();
        cat.setName("Test");
        cat.setSlug("test");
        cat = categoryRepository.save(cat);

        laptop = product(shopA, cat, "Laptop", 20_000_000, 10);
        book = product(shopB, cat, "Sách", 100_000, 5);

        address = new Address();
        address.setUser(customer);
        address.setRecipientName("Khách Test");
        address.setPhone("0912345678");
        address.setProvince("Hà Nội");
        address.setWard("Phường Bách Khoa");
        address.setDetail("1 Đại Cồ Việt");
        address.setDefaultAddress(true);
        address = addressRepository.save(address);

        Voucher v = new Voucher();
        v.setCode("SALE10");
        v.setDiscountType(DiscountType.PERCENT);
        v.setDiscountValue(BigDecimal.TEN);
        v.setMaxDiscount(BigDecimal.valueOf(100_000));
        v.setMinOrderValue(BigDecimal.ZERO);
        v.setQuantity(10);
        v.setPerUserLimit(1);
        v.setStartAt(LocalDateTime.now().minusDays(1));
        v.setEndAt(LocalDateTime.now().plusDays(1));
        voucherRepository.save(v);
    }

    @Test
    void placeOrderSplitsPerShopAppliesVoucherAndReducesStock() {
        cartService.add(customer, laptop.getId(), 1);
        cartService.add(customer, book.getId(), 2);

        CheckoutPreview preview = checkoutService.preview(customer, "SALE10");
        assertTrue(preview.voucherApplied());
        assertEquals(2, preview.groups().size());
        // 10% của 20.200.000 = 2.020.000 nhưng tối đa 100.000 -> phân bổ theo tỷ lệ, tổng đúng 100.000
        assertEquals(new BigDecimal("100000"), preview.discountTotal());
        // Shop A đạt ngưỡng freeship, shop B (200.000) chịu phí 30.000
        assertEquals(new BigDecimal("30000"), preview.shippingTotal());

        CheckoutForm form = new CheckoutForm();
        form.setAddressId(address.getId());
        form.setPaymentMethod(PaymentMethod.COD);
        form.setVoucherCode("SALE10");
        List<Order> orders = checkoutService.placeOrder(customer, form);

        assertEquals(2, orders.size());
        assertEquals(orders.get(0).getCheckoutGroup(), orders.get(1).getCheckoutGroup());
        assertEquals(9, productRepository.findById(laptop.getId()).orElseThrow().getStock());
        assertEquals(3, productRepository.findById(book.getId()).orElseThrow().getStock());
        assertEquals(0, cartService.count(customer.getId()));
        assertEquals(1, voucherRepository.findByCodeIgnoreCase("SALE10").orElseThrow().getUsedCount());

        Order laptopOrder = orders.stream().filter(o -> o.getShop().getId().equals(shopA.getId())).findFirst().orElseThrow();
        BigDecimal net = laptopOrder.getSubtotal().subtract(laptopOrder.getDiscount());
        assertEquals(net.multiply(new BigDecimal("0.05")).setScale(0, java.math.RoundingMode.HALF_UP), laptopOrder.getCommissionAmount());
        assertEquals(net.subtract(laptopOrder.getCommissionAmount()), laptopOrder.getSellerEarnings());
        assertEquals(OrderStatus.PENDING, laptopOrder.getStatus());
        assertEquals(1, laptopOrder.getStatusHistory().size());
    }

    @Test
    void fullLifecycleCreditsSellerWalletAfterCompletion() {
        cartService.add(customer, book.getId(), 1);
        CheckoutForm form = new CheckoutForm();
        form.setAddressId(address.getId());
        form.setPaymentMethod(PaymentMethod.COD);
        Order order = checkoutService.placeOrder(customer, form).get(0);
        String code = order.getCode();

        assertThrows(BusinessException.class, () -> orderService.ship(code, shopB), "Chưa xác nhận thì không thể giao");
        orderService.confirm(code, shopB);
        orderService.ship(code, shopB);
        orderService.deliver(code, shopB);
        assertEquals(PaymentStatus.PAID, orderRepository.findByCode(code).orElseThrow().getPaymentStatus());

        orderService.confirmReceived(code, customer);
        Order done = orderRepository.findByCode(code).orElseThrow();
        assertEquals(OrderStatus.COMPLETED, done.getStatus());
        assertEquals(done.getSellerEarnings(), shopRepository.findById(shopB.getId()).orElseThrow().getBalance());
        assertEquals(1, productRepository.findById(book.getId()).orElseThrow().getSoldCount());
        assertEquals(5, done.getStatusHistory().size());
    }

    @Test
    void customerCancelRestoresStockAndSellerCannotShipCancelledOrder() {
        cartService.add(customer, laptop.getId(), 2);
        CheckoutForm form = new CheckoutForm();
        form.setAddressId(address.getId());
        form.setPaymentMethod(PaymentMethod.COD);
        Order order = checkoutService.placeOrder(customer, form).get(0);
        assertEquals(8, productRepository.findById(laptop.getId()).orElseThrow().getStock());

        orderService.cancelByCustomer(order.getCode(), customer, "Đổi ý");
        assertEquals(OrderStatus.CANCELLED, orderRepository.findByCode(order.getCode()).orElseThrow().getStatus());
        assertEquals(10, productRepository.findById(laptop.getId()).orElseThrow().getStock());
        assertThrows(BusinessException.class, () -> orderService.confirm(order.getCode(), shopA));
    }

    @Test
    void cannotOrderMoreThanStock() {
        assertThrows(BusinessException.class, () -> cartService.add(customer, book.getId(), 6));
    }

    // ---------- helpers ----------

    private User user(String email, String name, Role... roles) {
        User u = new User();
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode("123456"));
        u.setFullName(name);
        u.setRoles(Set.of(roles));
        return userRepository.save(u);
    }

    private Shop shop(User owner, String name) {
        Shop s = new Shop();
        s.setOwner(owner);
        s.setName(name);
        s.setSlug(name.toLowerCase().replace(' ', '-'));
        s.setPhone("0900000000");
        s.setAddress("Hà Nội");
        s.setStatus(ShopStatus.ACTIVE);
        return shopRepository.save(s);
    }

    private Product product(Shop shop, Category cat, String name, long price, int stock) {
        Product p = new Product();
        p.setShop(shop);
        p.setCategory(cat);
        p.setName(name);
        p.setSlug(name.toLowerCase() + "-" + shop.getId());
        p.setPrice(BigDecimal.valueOf(price));
        p.setStock(stock);
        p.setStatus(ProductStatus.ACTIVE);
        return productRepository.save(p);
    }
}
