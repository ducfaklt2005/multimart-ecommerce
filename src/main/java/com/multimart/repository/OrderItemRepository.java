package com.multimart.repository;

import com.multimart.dto.TopProductStat;
import com.multimart.model.OrderItem;
import com.multimart.model.Product;
import com.multimart.model.Shop;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    boolean existsByProduct(Product product);

    @Query("""
            select new com.multimart.dto.TopProductStat(p.id, p.name, p.slug, p.thumbnail, sum(oi.quantity), sum(oi.lineTotal))
            from OrderItem oi join oi.product p join oi.order o
            where o.status = com.multimart.model.enums.OrderStatus.COMPLETED
            group by p.id, p.name, p.slug, p.thumbnail
            order by sum(oi.quantity) desc
            """)
    List<TopProductStat> topProducts(Pageable pageable);

    @Query("""
            select new com.multimart.dto.TopProductStat(p.id, p.name, p.slug, p.thumbnail, sum(oi.quantity), sum(oi.lineTotal))
            from OrderItem oi join oi.product p join oi.order o
            where o.status = com.multimart.model.enums.OrderStatus.COMPLETED and o.shop = :shop
            group by p.id, p.name, p.slug, p.thumbnail
            order by sum(oi.quantity) desc
            """)
    List<TopProductStat> topProductsOfShop(@Param("shop") Shop shop, Pageable pageable);
}
