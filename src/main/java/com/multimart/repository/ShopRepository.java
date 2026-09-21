package com.multimart.repository;

import com.multimart.model.Shop;
import com.multimart.model.User;
import com.multimart.model.enums.ShopStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ShopRepository extends JpaRepository<Shop, Long> {

    Optional<Shop> findBySlug(String slug);

    Optional<Shop> findByOwner(User owner);

    Optional<Shop> findByOwnerId(Long ownerId);

    boolean existsBySlug(String slug);

    boolean existsByOwner(User owner);

    long countByStatus(ShopStatus status);

    List<Shop> findByStatus(ShopStatus status, Pageable pageable);

    @Query(value = """
            select s from Shop s join fetch s.owner
            where (:keyword is null or lower(s.name) like lower(concat('%', :keyword, '%')))
              and (:status is null or s.status = :status)
            order by s.id desc
            """,
            countQuery = """
            select count(s) from Shop s
            where (:keyword is null or lower(s.name) like lower(concat('%', :keyword, '%')))
              and (:status is null or s.status = :status)
            """)
    Page<Shop> search(@Param("keyword") String keyword, @Param("status") ShopStatus status, Pageable pageable);

    @Query(value = """
            select s from Shop s
            where s.status = com.multimart.model.enums.ShopStatus.ACTIVE
              and (:keyword is null or lower(s.name) like lower(concat('%', :keyword, '%')))
            """,
            countQuery = """
            select count(s) from Shop s
            where s.status = com.multimart.model.enums.ShopStatus.ACTIVE
              and (:keyword is null or lower(s.name) like lower(concat('%', :keyword, '%')))
            """)
    Page<Shop> searchActive(@Param("keyword") String keyword, Pageable pageable);

    @Query("""
            select s from Shop s
            where s.status = com.multimart.model.enums.ShopStatus.ACTIVE
              and lower(s.name) like lower(concat('%', :keyword, '%'))
            order by s.soldCount desc
            """)
    List<Shop> suggest(@Param("keyword") String keyword, Pageable pageable);
}
