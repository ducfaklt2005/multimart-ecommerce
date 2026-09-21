package com.multimart.repository;

import com.multimart.model.Product;
import com.multimart.model.User;
import com.multimart.model.WishlistItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.Set;

public interface WishlistItemRepository extends JpaRepository<WishlistItem, Long> {

    Optional<WishlistItem> findByUserAndProduct(User user, Product product);

    boolean existsByUserAndProduct(User user, Product product);

    long countByUser(User user);

    @Query(value = "select w from WishlistItem w join fetch w.product p join fetch p.shop where w.user = :user order by w.id desc",
            countQuery = "select count(w) from WishlistItem w where w.user = :user")
    Page<WishlistItem> findByUser(@Param("user") User user, Pageable pageable);

    @Query("select w.product.id from WishlistItem w where w.user.id = :userId")
    Set<Long> findProductIdsByUser(@Param("userId") Long userId);
}
