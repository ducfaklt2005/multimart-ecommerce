package com.multimart.repository;

import com.multimart.model.CartItem;
import com.multimart.model.Product;
import com.multimart.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    @Query("""
            select c from CartItem c
            join fetch c.product p
            join fetch p.shop
            where c.user = :user
            order by c.id asc
            """)
    List<CartItem> findCart(@Param("user") User user);

    Optional<CartItem> findByUserAndProduct(User user, Product product);

    Optional<CartItem> findByIdAndUser(Long id, User user);

    @Query("select coalesce(sum(c.quantity), 0) from CartItem c where c.user.id = :userId")
    int countItems(@Param("userId") Long userId);

    @Modifying
    @Query("delete from CartItem c where c.user = :user")
    void clearCart(@Param("user") User user);
}
