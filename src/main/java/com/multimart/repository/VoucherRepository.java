package com.multimart.repository;

import com.multimart.model.Shop;
import com.multimart.model.Voucher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VoucherRepository extends JpaRepository<Voucher, Long> {

    Optional<Voucher> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    Optional<Voucher> findByIdAndShop(Long id, Shop shop);

    Optional<Voucher> findByIdAndShopIsNull(Long id);

    Page<Voucher> findByShopOrderByIdDesc(Shop shop, Pageable pageable);

    Page<Voucher> findByShopIsNullOrderByIdDesc(Pageable pageable);

    @Query("""
            select v from Voucher v
            where v.shop is null and v.active = true and v.startAt <= :now and v.endAt >= :now and v.usedCount < v.quantity
            order by v.endAt asc
            """)
    List<Voucher> findActivePlatformVouchers(@Param("now") LocalDateTime now, Pageable pageable);

    @Query("""
            select v from Voucher v
            where v.shop = :shop and v.active = true and v.startAt <= :now and v.endAt >= :now and v.usedCount < v.quantity
            order by v.endAt asc
            """)
    List<Voucher> findActiveShopVouchers(@Param("shop") Shop shop, @Param("now") LocalDateTime now);

    @Query("""
            select v from Voucher v
            where v.active = true and v.startAt <= :now and v.endAt >= :now and v.usedCount < v.quantity
              and (v.shop is null or v.shop in :shops)
            order by v.shop.id asc, v.endAt asc
            """)
    List<Voucher> findUsableForCheckout(@Param("now") LocalDateTime now, @Param("shops") List<Shop> shops);
}
