package com.multimart.repository;

import com.multimart.model.Shop;
import com.multimart.model.ShopFollow;
import com.multimart.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ShopFollowRepository extends JpaRepository<ShopFollow, Long> {

    Optional<ShopFollow> findByUserAndShop(User user, Shop shop);

    boolean existsByUserAndShop(User user, Shop shop);

    long countByShop(Shop shop);

    @Query(value = "select f from ShopFollow f join fetch f.shop where f.user = :user order by f.id desc",
            countQuery = "select count(f) from ShopFollow f where f.user = :user")
    Page<ShopFollow> findByUser(@Param("user") User user, Pageable pageable);

    @Query("select f.user from ShopFollow f where f.shop = :shop")
    List<User> findFollowers(@Param("shop") Shop shop);
}
