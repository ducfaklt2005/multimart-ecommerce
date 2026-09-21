package com.multimart.repository;

import com.multimart.model.Shop;
import com.multimart.model.WalletTransaction;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WalletTransactionRepository extends JpaRepository<WalletTransaction, Long> {

    Page<WalletTransaction> findByShopOrderByIdDesc(Shop shop, Pageable pageable);
}
