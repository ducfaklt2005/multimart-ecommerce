package com.multimart.repository;

import com.multimart.model.Payout;
import com.multimart.model.Shop;
import com.multimart.model.enums.PayoutStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface PayoutRepository extends JpaRepository<Payout, Long> {

    Page<Payout> findByShopOrderByIdDesc(Shop shop, Pageable pageable);

    @Query(value = "select p from Payout p join fetch p.shop where (:status is null or p.status = :status) order by p.id desc",
            countQuery = "select count(p) from Payout p where (:status is null or p.status = :status)")
    Page<Payout> search(@Param("status") PayoutStatus status, Pageable pageable);

    long countByStatus(PayoutStatus status);

    boolean existsByShopAndStatus(Shop shop, PayoutStatus status);

    @Query("select coalesce(sum(p.amount), 0) from Payout p where p.shop = :shop and p.status = com.multimart.model.enums.PayoutStatus.APPROVED")
    BigDecimal sumApproved(@Param("shop") Shop shop);
}
