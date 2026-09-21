package com.multimart.repository;

import com.multimart.model.Category;
import com.multimart.model.Product;
import com.multimart.model.Shop;
import com.multimart.model.enums.ProductStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    Optional<Product> findBySlug(String slug);

    boolean existsBySlug(String slug);

    Optional<Product> findByIdAndShop(Long id, Shop shop);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query("update Product p set p.viewCount = p.viewCount + 1 where p.id = :id")
    void incrementViewCount(@Param("id") Long id);

    long countByShop(Shop shop);

    long countByShopAndStatus(Shop shop, ProductStatus status);

    long countByStatus(ProductStatus status);

    long countByCategory(Category category);

    List<Product> findByShopAndStatusAndStockLessThanEqualOrderByStockAsc(Shop shop, ProductStatus status, int stock, Pageable pageable);

    @Query("""
            select p from Product p join fetch p.shop s
            where p.status = com.multimart.model.enums.ProductStatus.ACTIVE
              and s.status = com.multimart.model.enums.ShopStatus.ACTIVE
              and p.category = :category and p.id <> :excludeId
            order by p.soldCount desc
            """)
    List<Product> findRelated(@Param("category") Category category, @Param("excludeId") Long excludeId, Pageable pageable);

    @Query("""
            select p from Product p join fetch p.shop s
            where p.status = com.multimart.model.enums.ProductStatus.ACTIVE
              and s.status = com.multimart.model.enums.ShopStatus.ACTIVE
              and lower(p.name) like lower(concat('%', :keyword, '%'))
            order by p.soldCount desc
            """)
    List<Product> suggest(@Param("keyword") String keyword, Pageable pageable);

    @Query("""
            select p from Product p join fetch p.shop s
            where p.status = com.multimart.model.enums.ProductStatus.ACTIVE
              and s.status = com.multimart.model.enums.ShopStatus.ACTIVE
              and p.id in :ids
            """)
    List<Product> findActiveByIds(@Param("ids") List<Long> ids);

    @Query(value = """
            select p from Product p join fetch p.shop
            where (:keyword is null or lower(p.name) like lower(concat('%', :keyword, '%')))
              and (:status is null or p.status = :status)
            order by p.id desc
            """,
            countQuery = """
            select count(p) from Product p
            where (:keyword is null or lower(p.name) like lower(concat('%', :keyword, '%')))
              and (:status is null or p.status = :status)
            """)
    Page<Product> adminSearch(@Param("keyword") String keyword, @Param("status") ProductStatus status, Pageable pageable);

    @Query(value = """
            select p from Product p join fetch p.category
            where p.shop = :shop
              and (:keyword is null or lower(p.name) like lower(concat('%', :keyword, '%')))
              and (:status is null or p.status = :status)
            order by p.id desc
            """,
            countQuery = """
            select count(p) from Product p
            where p.shop = :shop
              and (:keyword is null or lower(p.name) like lower(concat('%', :keyword, '%')))
              and (:status is null or p.status = :status)
            """)
    Page<Product> sellerSearch(@Param("shop") Shop shop, @Param("keyword") String keyword,
                               @Param("status") ProductStatus status, Pageable pageable);
}
