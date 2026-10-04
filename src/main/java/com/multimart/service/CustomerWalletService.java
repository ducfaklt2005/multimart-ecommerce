package com.multimart.service;

import com.multimart.dto.TopUpForm;
import com.multimart.exception.BusinessException;
import com.multimart.model.CustomerWalletTransaction;
import com.multimart.model.User;
import com.multimart.model.enums.CustomerWalletTxType;
import com.multimart.model.enums.NotificationType;
import com.multimart.repository.CustomerWalletTransactionRepository;
import com.multimart.repository.UserRepository;
import com.multimart.util.CodeGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Quản lý Ví khách hàng (Ví MultiMart): nạp tiền từ ngân hàng, thanh toán đơn hàng bằng ví, hoàn tiền về ví.
 */
@Service
@RequiredArgsConstructor
public class CustomerWalletService {

    private final CustomerWalletTransactionRepository txRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Transactional
    public CustomerWalletTransaction topUp(User user, TopUpForm form) {
        if (form.getAmount() == null) {
            throw new BusinessException("Vui lòng nhập số tiền cần nạp");
        }
        BigDecimal amount = form.getAmount().setScale(0, RoundingMode.DOWN);
        if (amount.compareTo(BigDecimal.valueOf(10000)) < 0) {
            throw new BusinessException("Số tiền nạp tối thiểu là 10.000₫");
        }
        if (amount.compareTo(BigDecimal.valueOf(100000000)) > 0) {
            throw new BusinessException("Số tiền nạp tối đa mỗi lần là 100.000.000₫");
        }
        User managed = userRepository.findById(user.getId()).orElseThrow();
        managed.setWalletBalance(managed.getWalletBalance().add(amount));
        userRepository.save(managed);
        user.setWalletBalance(managed.getWalletBalance());

        String ref = "NAP" + CodeGenerator.checkoutGroup().substring(0, 8).toUpperCase();
        String maskedAcc = maskAccount(form.getBankAccount());
        String desc = "Nạp tiền từ ngân hàng " + form.getBankName() + " (" + maskedAcc + ")";

        CustomerWalletTransaction tx = new CustomerWalletTransaction();
        tx.setUser(managed);
        tx.setType(CustomerWalletTxType.TOPUP);
        tx.setAmount(amount);
        tx.setBalanceAfter(managed.getWalletBalance());
        tx.setBankName(form.getBankName());
        tx.setBankAccount(maskedAcc);
        tx.setDescription(desc);
        tx.setReference(ref);
        tx = txRepository.save(tx);

        notificationService.notify(managed, NotificationType.WALLET,
                "Nạp tiền vào Ví MultiMart thành công",
                "Bạn vừa nạp +" + money(amount) + " từ " + form.getBankName() + ". Số dư hiện tại: " + money(managed.getWalletBalance()),
                "/account/wallet");
        return tx;
    }

    @Transactional
    public CustomerWalletTransaction payOrder(User user, BigDecimal amount, String description, String reference) {
        if (amount == null || amount.signum() <= 0) return null;
        User managed = userRepository.findById(user.getId()).orElseThrow();
        if (managed.getWalletBalance().compareTo(amount) < 0) {
            throw new BusinessException("Số dư Ví MultiMart không đủ (" + money(managed.getWalletBalance())
                    + "). Vui lòng nạp thêm tiền vào ví hoặc chọn phương thức thanh toán khác.");
        }
        managed.setWalletBalance(managed.getWalletBalance().subtract(amount));
        userRepository.save(managed);
        user.setWalletBalance(managed.getWalletBalance());

        CustomerWalletTransaction tx = new CustomerWalletTransaction();
        tx.setUser(managed);
        tx.setType(CustomerWalletTxType.PAYMENT);
        tx.setAmount(amount);
        tx.setBalanceAfter(managed.getWalletBalance());
        tx.setDescription(description);
        tx.setReference(reference);
        tx = txRepository.save(tx);

        notificationService.notify(managed, NotificationType.WALLET,
                "Thanh toán qua Ví MultiMart",
                "Đã trừ -" + money(amount) + " (" + description + "). Số dư hiện tại: " + money(managed.getWalletBalance()),
                "/account/wallet");
        return tx;
    }

    @Transactional
    public CustomerWalletTransaction refundOrder(User user, BigDecimal amount, String description, String reference) {
        if (amount == null || amount.signum() <= 0) return null;
        User managed = userRepository.findById(user.getId()).orElseThrow();
        managed.setWalletBalance(managed.getWalletBalance().add(amount));
        userRepository.save(managed);
        user.setWalletBalance(managed.getWalletBalance());

        CustomerWalletTransaction tx = new CustomerWalletTransaction();
        tx.setUser(managed);
        tx.setType(CustomerWalletTxType.REFUND);
        tx.setAmount(amount);
        tx.setBalanceAfter(managed.getWalletBalance());
        tx.setDescription(description);
        tx.setReference(reference);
        tx = txRepository.save(tx);

        notificationService.notify(managed, NotificationType.WALLET,
                "Hoàn tiền vào Ví MultiMart",
                "Hoàn +" + money(amount) + " (" + description + "). Số dư hiện tại: " + money(managed.getWalletBalance()),
                "/account/wallet");
        return tx;
    }

    @Transactional(readOnly = true)
    public Page<CustomerWalletTransaction> transactions(User user, Pageable pageable) {
        return txRepository.findByUserOrderByIdDesc(user, pageable);
    }

    @Transactional(readOnly = true)
    public BigDecimal totalTopUp(User user) {
        return txRepository.sumByUserAndType(user, CustomerWalletTxType.TOPUP);
    }

    @Transactional(readOnly = true)
    public BigDecimal totalPaidByWallet(User user) {
        return txRepository.sumByUserAndType(user, CustomerWalletTxType.PAYMENT);
    }

    private static String maskAccount(String acc) {
        if (acc == null) return "****";
        String clean = acc.trim();
        if (clean.length() <= 4) return clean;
        return "****" + clean.substring(clean.length() - 4);
    }

    private static String money(BigDecimal v) {
        return String.format("%,d", v.longValue()).replace(',', '.') + "₫";
    }
}
