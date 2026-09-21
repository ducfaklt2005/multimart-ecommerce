package com.multimart.repository;

import com.multimart.dto.OrderPoint;
import com.multimart.dto.ShopRevenueStat;
import com.multimart.model.Order;
import com.multimart.model.Shop;
import com.multimart.model.User;
import com.multimart.model.enums.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByCode(String code);

    Optional<Order> findByCodeAndCustomer(String code, User customer);

    Optional<Order> findByCodeAndShop(String code, Shop shop);

    List<Order> findByCheckoutGroupAndCustomerOrderByIdAsc(String checkoutGroup, User customer);

    @Query(value = """
            select o from Order o join fetch o.shop
            where o.customer = :customer and (:status is null or o.status = :status)
            order by o.id desc
            """,
            countQuery = "select count(o) from Order o where o.customer = :customer and (:status is null or o.status = :status)")
    Page<Order> findByCustomer(@Param("customer") User customer, @Param("status") OrderStatus status, Pageable pageable);

    @Query(value = """
            select o from Order o join fetch o.customer
            where o.shop = :shop
              and (:status is null or o.status = :status)
              and (:keyword is null or lower(o.code) like lower(concat('%', :keyword, '%'))
                   or lower(o.recipientName) like lower(concat('%', :keyword, '%')))
            order by o.id desc
            """,
            countQuery = """
            select count(o) from Order o
            where o.shop = :shop
              and (:status is null or o.status = :status)
              and (:keyword is null or lower(o.code) like lower(concat('%', :keyword, '%'))
                   or lower(o.recipientName) like lower(concat('%', :keyword, '%')))
            """)
    Page<Order> findByShop(@Param("shop") Shop shop, @Param("status") OrderStatus status,
                           @Param("keyword") String keyword, Pageable pageable);

    @Query(value = """
            select o from Order o join fetch o.customer join fetch o.shop
            where (:status is null or o.status = :status)
              and (:shopId is null or o.shop.id = :shopId)
              and (:keyword is null or lower(o.code) like lower(concat('%', :keyword, '%'))
                   or lower(o.recipientName) like lower(concat('%', :keyword, '%')))
            order by o.id desc
            """,
            countQuery = """
            select count(o) from Order o
            where (:status is null or o.status = :status)
              and (:shopId is null or o.shop.id = :shopId)
              and (:keyword is null or lower(o.code) like lower(concat('%', :keyword, '%'))
                   or lower(o.recipientName) like lower(concat('%', :keyword, '%')))
            """)
    Page<Order> adminSearch(@Param("status") OrderStatus status, @Param("shopId") Long shopId,
                            @Param("keyword") String keyword, Pageable pageable);

    long countByShopAndStatus(Shop shop, OrderStatus status);

    long countByShop(Shop shop);

    long countByStatus(OrderStatus status);

    long countByCustomer(User customer);

    long countByCreatedAtAfter(LocalDateTime time);

    long countByShopAndCreatedAtAfter(Shop shop, LocalDateTime time);

    @Query("select count(o) from Order o where o.customer = :customer and upper(o.voucherCode) = upper(:code) and o.status <> com.multimart.model.enums.OrderStatus.CANCELLED")
    long countVoucherUsage(@Param("customer") User customer, @Param("code") String code);

    List<Order> findByStatusAndDeliveredAtBefore(OrderStatus status, LocalDateTime before);

    @Query("select o from Order o join fetch o.customer where o.shop = :shop order by o.id desc")
    List<Order> findRecentOfShop(@Param("shop") Shop shop, Pageable pageable);

    @Query("select o from Order o join fetch o.customer join fetch o.shop order by o.id desc")
    List<Order> findRecent(Pageable pageable);

    @Query("select coalesce(sum(o.total), 0) from Order o where o.status <> com.multimart.model.enums.OrderStatus.CANCELLED")
    BigDecimal sumGmv();

    @Query("select coalesce(sum(o.commissionAmount), 0) from Order o where o.status = com.multimart.model.enums.OrderStatus.COMPLETED")
    BigDecimal sumCommission();

    @Query("select coalesce(sum(o.sellerEarnings), 0) from Order o where o.shop = :shop and o.status = com.multimart.model.enums.OrderStatus.COMPLETED")
    BigDecimal sumShopEarnings(@Param("shop") Shop shop);

    @Query("select coalesce(sum(o.total), 0) from Order o where o.shop = :shop and o.status <> com.multimart.model.enums.OrderStatus.CANCELLED")
    BigDecimal sumShopGmv(@Param("shop") Shop shop);

    @Query("select coalesce(sum(o.total), 0) from Order o where o.customer = :customer and o.status = com.multimart.model.enums.OrderStatus.COMPLETED")
    BigDecimal sumCustomerSpent(@Param("customer") User customer);

    @Query("""
            select new com.multimart.dto.OrderPoint(o.createdAt, o.total, o.sellerEarnings, o.commissionAmount, o.status)
            from Order o where o.createdAt >= :from
            """)
    List<OrderPoint> pointsSince(@Param("from") LocalDateTime from);

    @Query("""
            select new com.multimart.dto.OrderPoint(o.createdAt, o.total, o.sellerEarnings, o.commissionAmount, o.status)
            from Order o where o.shop = :shop and o.createdAt >= :from
            """)
    List<OrderPoint> shopPointsSince(@Param("shop") Shop shop, @Param("from") LocalDateTime from);

    @Query("""
            select new com.multimart.dto.ShopRevenueStat(s.id, s.name, s.slug, s.logo, count(o), sum(o.total), sum(o.commissionAmount))
            from Order o join o.shop s
            where o.status = com.multimart.model.enums.OrderStatus.COMPLETED
            group by s.id, s.name, s.slug, s.logo
            order by sum(o.total) desc
            """)
    List<ShopRevenueStat> topShops(Pageable pageable);
}
