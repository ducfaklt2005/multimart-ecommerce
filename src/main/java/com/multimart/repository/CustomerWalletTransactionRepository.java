package com.multimart.repository;

import com.multimart.model.CustomerWalletTransaction;
import com.multimart.model.User;
import com.multimart.model.enums.CustomerWalletTxType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface CustomerWalletTransactionRepository extends JpaRepository<CustomerWalletTransaction, Long> {

    Page<CustomerWalletTransaction> findByUserOrderByIdDesc(User user, Pageable pageable);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM CustomerWalletTransaction t WHERE t.user = :user AND t.type = :type")
    BigDecimal sumByUserAndType(@Param("user") User user, @Param("type") CustomerWalletTxType type);
}
