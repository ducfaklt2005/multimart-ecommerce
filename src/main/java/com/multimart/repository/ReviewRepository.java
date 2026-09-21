package com.multimart.repository;

import com.multimart.model.Order;
import com.multimart.model.Product;
import com.multimart.model.Review;
import com.multimart.model.Shop;
import com.multimart.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @Query(value = """
            select r from Review r join fetch r.user
            where r.product = :product and (:rating is null or r.rating = :rating)
            order by r.id desc
            """,
            countQuery = "select count(r) from Review r where r.product = :product and (:rating is null or r.rating = :rating)")
    Page<Review> findByProduct(@Param("product") Product product, @Param("rating") Integer rating, Pageable pageable);

    @Query(value = """
            select r from Review r join fetch r.user join fetch r.product p
            where p.shop = :shop
              and (:replied is null or (:replied = true and r.sellerReply is not null) or (:replied = false and r.sellerReply is null))
            order by r.id desc
            """,
            countQuery = """
            select count(r) from Review r join r.product p
            where p.shop = :shop
              and (:replied is null or (:replied = true and r.sellerReply is not null) or (:replied = false and r.sellerReply is null))
            """)
    Page<Review> findByShop(@Param("shop") Shop shop, @Param("replied") Boolean replied, Pageable pageable);

    @Query("select r from Review r join fetch r.product p where r.id = :id and p.shop = :shop")
    Optional<Review> findByIdAndShop(@Param("id") Long id, @Param("shop") Shop shop);

    boolean existsByUserAndProductAndOrder(User user, Product product, Order order);

    long countByProduct(Product product);

    @Query("select coalesce(avg(r.rating), 0) from Review r where r.product = :product")
    double averageRating(@Param("product") Product product);

    @Query("select r.rating, count(r) from Review r where r.product = :product group by r.rating")
    List<Object[]> ratingDistribution(@Param("product") Product product);

    @Query("select coalesce(avg(r.rating), 0) from Review r join r.product p where p.shop = :shop")
    double shopAverageRating(@Param("shop") Shop shop);

    @Query("select count(r) from Review r join r.product p where p.shop = :shop")
    long countByShop(@Param("shop") Shop shop);

    @Query("select count(r) from Review r join r.product p where p.shop = :shop and r.sellerReply is null")
    long countUnrepliedByShop(@Param("shop") Shop shop);

    @Query("select r from Review r join fetch r.user join fetch r.product p where p.shop = :shop order by r.id desc")
    List<Review> findLatestOfShop(@Param("shop") Shop shop, Pageable pageable);
}
