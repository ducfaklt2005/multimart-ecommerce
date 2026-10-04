package com.multimart.service;

import com.multimart.dto.OrderPoint;
import com.multimart.dto.ShopRevenueStat;
import com.multimart.dto.TopProductStat;
import com.multimart.model.Order;
import com.multimart.model.Product;
import com.multimart.model.Shop;
import com.multimart.model.enums.OrderStatus;
import com.multimart.model.enums.PayoutStatus;
import com.multimart.model.enums.ProductStatus;
import com.multimart.model.enums.Role;
import com.multimart.model.enums.ShopStatus;
import com.multimart.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * Số liệu thống kê cho dashboard admin và người bán.
 */
@Service
@RequiredArgsConstructor
public class DashboardService {

    private final UserRepository userRepository;
    private final ShopRepository shopRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PayoutRepository payoutRepository;
    private final ReviewRepository reviewRepository;
    private final ShopFollowRepository shopFollowRepository;

    public record AdminStats(long users, long customers, long sellers, long newUsers7d,
                             long shops, long pendingShops, long products, long activeProducts,
                             long orders, long pendingOrders, long orders7d,
                             BigDecimal gmv, BigDecimal commission, long pendingPayouts) {
    }

    public record SellerStats(long products, long activeProducts, long lowStock,
                              long orders, long pendingOrders, long shippingOrders, long ordersToday,
                              BigDecimal gmv, BigDecimal earnings, BigDecimal balance,
                              double rating, long reviews, long unrepliedReviews, long followers) {
    }

    /** Dữ liệu biểu đồ: nhãn + doanh thu + số đơn theo từng mốc. */
    public record ChartSeries(List<String> labels, List<Long> revenue, List<Long> orders) {
    }

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MM/yyyy");

    // ---------- Admin ----------

    @Transactional(readOnly = true)
    public AdminStats adminStats() {
        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        return new AdminStats(
                userRepository.count(),
                userRepository.countByRole(Role.CUSTOMER),
                userRepository.countByRole(Role.SELLER),
                userRepository.countByCreatedAtAfter(weekAgo),
                shopRepository.count(),
                shopRepository.countByStatus(ShopStatus.PENDING),
                productRepository.count(),
                productRepository.countByStatus(ProductStatus.ACTIVE),
                orderRepository.count(),
                orderRepository.countByStatus(OrderStatus.PENDING),
                orderRepository.countByCreatedAtAfter(weekAgo),
                orderRepository.sumGmv(),
                orderRepository.sumCommission(),
                payoutRepository.countByStatus(PayoutStatus.PENDING)
        );
    }

    @Transactional(readOnly = true)
    public ChartSeries adminDailyChart(int days) {
        LocalDateTime from = LocalDate.now().minusDays(days - 1).atStartOfDay();
        return daily(orderRepository.pointsSince(from), days);
    }

    @Transactional(readOnly = true)
    public ChartSeries adminMonthlyChart(int months) {
        LocalDateTime from = YearMonth.now().minusMonths(months - 1).atDay(1).atStartOfDay();
        return monthly(orderRepository.pointsSince(from), months);
    }

    @Transactional(readOnly = true)
    public List<TopProductStat> topProducts(int limit) {
        return orderItemRepository.topProducts(PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public List<ShopRevenueStat> topShops(int limit) {
        return orderRepository.topShops(PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public List<Order> recentOrders(int limit) {
        return orderRepository.findRecent(PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public Map<OrderStatus, Long> orderStatusBreakdown() {
        Map<OrderStatus, Long> map = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) map.put(s, orderRepository.countByStatus(s));
        return map;
    }

    // ---------- Người bán ----------

    @Transactional(readOnly = true)
    public SellerStats sellerStats(Shop shop) {
        LocalDateTime today = LocalDate.now().atStartOfDay();
        return new SellerStats(
                productRepository.countByShop(shop),
                productRepository.countByShopAndStatus(shop, ProductStatus.ACTIVE),
                productRepository.findByShopAndStatusAndStockLessThanEqualOrderByStockAsc(shop, ProductStatus.ACTIVE, 5, PageRequest.of(0, 100)).size(),
                orderRepository.countByShop(shop),
                orderRepository.countByShopAndStatus(shop, OrderStatus.PENDING),
                orderRepository.countByShopAndStatus(shop, OrderStatus.SHIPPING),
                orderRepository.countByShopAndCreatedAtAfter(shop, today),
                orderRepository.sumShopGmv(shop),
                orderRepository.sumShopEarnings(shop),
                shop.getBalance(),
                shop.getRating(),
                reviewRepository.countByShop(shop),
                reviewRepository.countUnrepliedByShop(shop),
                shopFollowRepository.countByShop(shop)
        );
    }

    @Transactional(readOnly = true)
    public ChartSeries sellerDailyChart(Shop shop, int days) {
        LocalDateTime from = LocalDate.now().minusDays(days - 1).atStartOfDay();
        return daily(orderRepository.shopPointsSince(shop, from), days);
    }

    @Transactional(readOnly = true)
    public ChartSeries sellerMonthlyChart(Shop shop, int months) {
        LocalDateTime from = YearMonth.now().minusMonths(months - 1).atDay(1).atStartOfDay();
        return monthly(orderRepository.shopPointsSince(shop, from), months);
    }

    @Transactional(readOnly = true)
    public List<TopProductStat> topProductsOfShop(Shop shop, int limit) {
        return orderItemRepository.topProductsOfShop(shop, PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public List<Order> recentOrdersOfShop(Shop shop, int limit) {
        return orderRepository.findRecentOfShop(shop, PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public List<Product> lowStockOfShop(Shop shop, int limit) {
        return productRepository.findByShopAndStatusAndStockLessThanEqualOrderByStockAsc(shop, ProductStatus.ACTIVE, 5, PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public Map<OrderStatus, Long> shopOrderStatusBreakdown(Shop shop) {
        Map<OrderStatus, Long> map = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) map.put(s, orderRepository.countByShopAndStatus(shop, s));
        return map;
    }

    // ---------- Tổng hợp ----------

    private ChartSeries daily(List<OrderPoint> points, int days) {
        LocalDate start = LocalDate.now().minusDays(days - 1);
        Map<LocalDate, long[]> buckets = new LinkedHashMap<>();
        for (int i = 0; i < days; i++) buckets.put(start.plusDays(i), new long[2]);
        for (OrderPoint p : points) {
            if (p.status() == OrderStatus.CANCELLED) continue;
            long[] b = buckets.get(p.createdAt().toLocalDate());
            if (b != null) {
                b[0] += p.total().longValue();
                b[1]++;
            }
        }
        return toSeries(buckets.entrySet().stream().map(e -> Map.entry(DAY.format(e.getKey()), e.getValue())).toList());
    }

    private ChartSeries monthly(List<OrderPoint> points, int months) {
        YearMonth start = YearMonth.now().minusMonths(months - 1);
        Map<YearMonth, long[]> buckets = new LinkedHashMap<>();
        for (int i = 0; i < months; i++) buckets.put(start.plusMonths(i), new long[2]);
        for (OrderPoint p : points) {
            if (p.status() == OrderStatus.CANCELLED) continue;
            long[] b = buckets.get(YearMonth.from(p.createdAt()));
            if (b != null) {
                b[0] += p.total().longValue();
                b[1]++;
            }
        }
        return toSeries(buckets.entrySet().stream().map(e -> Map.entry(MONTH.format(e.getKey()), e.getValue())).toList());
    }

    private ChartSeries toSeries(List<Map.Entry<String, long[]>> entries) {
        List<String> labels = new ArrayList<>();
        List<Long> revenue = new ArrayList<>();
        List<Long> orders = new ArrayList<>();
        for (Map.Entry<String, long[]> e : entries) {
            labels.add(e.getKey());
            revenue.add(e.getValue()[0]);
            orders.add(e.getValue()[1]);
        }
        return new ChartSeries(labels, revenue, orders);
    }
}
