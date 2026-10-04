package com.multimart.service;

import com.multimart.dto.PayoutForm;
import com.multimart.exception.BusinessException;
import com.multimart.exception.NotFoundException;
import com.multimart.model.Payout;
import com.multimart.model.Shop;
import com.multimart.model.User;
import com.multimart.model.WalletTransaction;
import com.multimart.model.enums.NotificationType;
import com.multimart.model.enums.PayoutStatus;
import com.multimart.model.enums.Role;
import com.multimart.model.enums.WalletTxType;
import com.multimart.repository.PayoutRepository;
import com.multimart.repository.ShopRepository;
import com.multimart.repository.UserRepository;
import com.multimart.repository.WalletTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Ví người bán: cộng doanh thu khi đơn hoàn thành, trừ khi rút tiền.
 */
@Service
@RequiredArgsConstructor
public class WalletService {

    private final WalletTransactionRepository walletTransactionRepository;
    private final PayoutRepository payoutRepository;
    private final ShopRepository shopRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    @Transactional
    public WalletTransaction credit(Shop shop, WalletTxType type, BigDecimal amount, String description, String reference) {
        if (amount == null || amount.signum() <= 0) return null;
        shop.setBalance(shop.getBalance().add(amount));
        shopRepository.save(shop);
        return record(shop, type, amount, description, reference);
    }

    @Transactional
    public WalletTransaction debit(Shop shop, WalletTxType type, BigDecimal amount, String description, String reference) {
        if (amount == null || amount.signum() <= 0) throw new BusinessException("Số tiền không hợp lệ");
        if (shop.getBalance().compareTo(amount) < 0) throw new BusinessException("Số dư không đủ");
        shop.setBalance(shop.getBalance().subtract(amount));
        shopRepository.save(shop);
        return record(shop, type, amount, description, reference);
    }

    private WalletTransaction record(Shop shop, WalletTxType type, BigDecimal amount, String description, String reference) {
        WalletTransaction tx = new WalletTransaction();
        tx.setShop(shop);
        tx.setType(type);
        tx.setAmount(amount);
        tx.setBalanceAfter(shop.getBalance());
        tx.setDescription(description);
        tx.setReference(reference);
        return walletTransactionRepository.save(tx);
    }

    @Transactional(readOnly = true)
    public Page<WalletTransaction> transactions(Shop shop, Pageable pageable) {
        return walletTransactionRepository.findByShopOrderByIdDesc(shop, pageable);
    }

    // ---------- Rút tiền ----------

    @Transactional(readOnly = true)
    public Page<Payout> payoutsOfShop(Shop shop, Pageable pageable) {
        return payoutRepository.findByShopOrderByIdDesc(shop, pageable);
    }

    @Transactional(readOnly = true)
    public boolean hasPendingPayout(Shop shop) {
        return payoutRepository.existsByShopAndStatus(shop, PayoutStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public BigDecimal totalWithdrawn(Shop shop) {
        return payoutRepository.sumApproved(shop);
    }

    @Transactional
    public Payout requestPayout(Shop shop, PayoutForm form) {
        if (shop.getBankName() == null || shop.getBankAccountNumber() == null || shop.getBankAccountName() == null) {
            throw new BusinessException("Vui lòng cập nhật thông tin tài khoản ngân hàng trong phần Cài đặt shop trước");
        }
        if (hasPendingPayout(shop)) throw new BusinessException("Bạn đang có một yêu cầu rút tiền chờ duyệt");
        BigDecimal amount = form.getAmount().setScale(0, java.math.RoundingMode.DOWN);
        if (amount.compareTo(shop.getBalance()) > 0) throw new BusinessException("Số tiền rút vượt quá số dư khả dụng");

        Payout p = new Payout();
        p.setShop(shop);
        p.setAmount(amount);
        p.setBankName(shop.getBankName());
        p.setBankAccountNumber(shop.getBankAccountNumber());
        p.setBankAccountName(shop.getBankAccountName());
        p.setNote(form.getNote() == null || form.getNote().isBlank() ? null : form.getNote().trim());
        p.setStatus(PayoutStatus.PENDING);
        p = payoutRepository.save(p);

        debit(shop, WalletTxType.PAYOUT, amount, "Yêu cầu rút tiền " + p.getCode(), p.getCode());

        notificationService.notify(shop.getOwner(), NotificationType.WALLET, "Đã tạo yêu cầu rút tiền #" + p.getCode(),
                "Yêu cầu rút " + money(amount) + " về ngân hàng " + shop.getBankName() + " đang chờ Quản trị viên duyệt.", "/seller/wallet");
        for (User admin : userRepository.findByRole(Role.ADMIN)) {
            notificationService.notify(admin, NotificationType.WALLET, "Yêu cầu rút tiền mới",
                    "Shop " + shop.getName() + " yêu cầu rút " + money(amount), "/admin/payouts");
        }
        return p;
    }

    @Transactional(readOnly = true)
    public Page<Payout> adminPayouts(PayoutStatus status, Pageable pageable) {
        return payoutRepository.search(status, pageable);
    }

    @Transactional(readOnly = true)
    public long countPendingPayouts() {
        return payoutRepository.countByStatus(PayoutStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public Payout getPayout(Long id) {
        return payoutRepository.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy yêu cầu rút tiền"));
    }

    @Transactional
    public void approvePayout(Long id, String adminNote) {
        Payout p = getPayout(id);
        if (p.getStatus() != PayoutStatus.PENDING) throw new BusinessException("Yêu cầu đã được xử lý");
        p.setStatus(PayoutStatus.APPROVED);
        p.setAdminNote(trimToNull(adminNote));
        p.setProcessedAt(LocalDateTime.now());
        notificationService.notify(p.getShop().getOwner(), NotificationType.WALLET, "Rút tiền thành công",
                "Yêu cầu " + p.getCode() + " (" + money(p.getAmount()) + ") đã được chuyển khoản.", "/seller/wallet");
    }

    @Transactional
    public void rejectPayout(Long id, String adminNote) {
        Payout p = getPayout(id);
        if (p.getStatus() != PayoutStatus.PENDING) throw new BusinessException("Yêu cầu đã được xử lý");
        p.setStatus(PayoutStatus.REJECTED);
        p.setAdminNote(trimToNull(adminNote));
        p.setProcessedAt(LocalDateTime.now());
        credit(p.getShop(), WalletTxType.PAYOUT_REFUND, p.getAmount(), "Hoàn lại yêu cầu rút tiền " + p.getCode(), p.getCode());
        notificationService.notify(p.getShop().getOwner(), NotificationType.WALLET, "Yêu cầu rút tiền bị từ chối",
                "Yêu cầu " + p.getCode() + " bị từ chối" + (adminNote == null || adminNote.isBlank() ? "." : ": " + adminNote)
                        + " Số tiền đã được hoàn về ví.", "/seller/wallet");
    }

    private static String money(BigDecimal v) {
        return String.format("%,d", v.longValue()).replace(',', '.') + "₫";
    }

    private static String trimToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
