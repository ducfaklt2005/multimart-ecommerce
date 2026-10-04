package com.multimart.service;

import com.multimart.dto.VoucherForm;
import com.multimart.exception.BusinessException;
import com.multimart.exception.NotFoundException;
import com.multimart.model.Shop;
import com.multimart.model.User;
import com.multimart.model.Voucher;
import com.multimart.model.enums.NotificationType;
import com.multimart.repository.OrderRepository;
import com.multimart.repository.ShopFollowRepository;
import com.multimart.repository.VoucherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class VoucherService {

    private final VoucherRepository voucherRepository;
    private final OrderRepository orderRepository;
    private final ShopFollowRepository shopFollowRepository;
    private final NotificationService notificationService;

    // ---------- Danh sách ----------

    @Transactional(readOnly = true)
    public Page<Voucher> pageForShop(Shop shop, Pageable pageable) {
        return voucherRepository.findByShopOrderByIdDesc(shop, pageable);
    }

    @Transactional(readOnly = true)
    public Page<Voucher> pagePlatform(Pageable pageable) {
        return voucherRepository.findByShopIsNullOrderByIdDesc(pageable);
    }

    @Transactional(readOnly = true)
    public List<Voucher> activePlatformVouchers(int limit) {
        return voucherRepository.findActivePlatformVouchers(LocalDateTime.now(), PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public List<Voucher> activeShopVouchers(Shop shop) {
        return voucherRepository.findActiveShopVouchers(shop, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<Voucher> usableForCheckout(List<Shop> shops) {
        if (shops == null || shops.isEmpty()) return activePlatformVouchers(10);
        return voucherRepository.findUsableForCheckout(LocalDateTime.now(), shops);
    }

    @Transactional(readOnly = true)
    public Voucher getForShop(Long id, Shop shop) {
        return voucherRepository.findByIdAndShop(id, shop).orElseThrow(() -> new NotFoundException("Không tìm thấy voucher"));
    }

    @Transactional(readOnly = true)
    public Voucher getPlatform(Long id) {
        return voucherRepository.findByIdAndShopIsNull(id).orElseThrow(() -> new NotFoundException("Không tìm thấy voucher"));
    }

    // ---------- CRUD ----------

    public VoucherForm toForm(Voucher v) {
        VoucherForm f = new VoucherForm();
        f.setId(v.getId());
        f.setCode(v.getCode());
        f.setDescription(v.getDescription());
        f.setDiscountType(v.getDiscountType());
        f.setDiscountValue(v.getDiscountValue());
        f.setMaxDiscount(v.getMaxDiscount());
        f.setMinOrderValue(v.getMinOrderValue());
        f.setQuantity(v.getQuantity());
        f.setPerUserLimit(v.getPerUserLimit());
        f.setStartAt(v.getStartAt());
        f.setEndAt(v.getEndAt());
        f.setActive(v.isActive());
        return f;
    }

    /** @param shop null nếu là voucher toàn sàn */
    @Transactional
    public Voucher save(Shop shop, VoucherForm form) {
        if (form.getStartAt() != null && form.getEndAt() != null && !form.getEndAt().isAfter(form.getStartAt())) {
            throw new BusinessException("Thời gian kết thúc phải sau thời gian bắt đầu");
        }
        boolean isNew = form.getId() == null;
        Voucher v;
        if (isNew) {
            v = new Voucher();
            v.setShop(shop);
        } else {
            v = shop == null ? getPlatform(form.getId()) : getForShop(form.getId(), shop);
        }
        String code = form.getCode().trim().toUpperCase(Locale.ROOT);
        voucherRepository.findByCodeIgnoreCase(code).ifPresent(existing -> {
            if (!existing.getId().equals(v.getId())) throw new BusinessException("Mã voucher đã tồn tại");
        });
        v.setCode(code);
        v.setDescription(form.getDescription() == null || form.getDescription().isBlank() ? null : form.getDescription().trim());
        v.setDiscountType(form.getDiscountType());
        v.setDiscountValue(form.getDiscountValue().setScale(0, java.math.RoundingMode.HALF_UP));
        v.setMaxDiscount(form.getMaxDiscount() == null || form.getMaxDiscount().signum() == 0
                ? null : form.getMaxDiscount().setScale(0, java.math.RoundingMode.HALF_UP));
        v.setMinOrderValue(form.getMinOrderValue() == null ? BigDecimal.ZERO
                : form.getMinOrderValue().setScale(0, java.math.RoundingMode.HALF_UP));
        v.setQuantity(form.getQuantity());
        v.setPerUserLimit(form.getPerUserLimit());
        v.setStartAt(form.getStartAt());
        v.setEndAt(form.getEndAt());
        v.setActive(form.isActive());
        Voucher saved = voucherRepository.save(v);
        if (isNew && saved.isActive() && shop != null) {
            for (User follower : shopFollowRepository.findFollowers(shop)) {
                notificationService.notify(follower, NotificationType.PROMO,
                        "Mã giảm giá mới từ " + shop.getName(),
                        "Nhập mã " + saved.getCode() + " để nhận ưu đãi khi mua sắm tại " + shop.getName() + "!",
                        "/shops/" + shop.getSlug());
            }
        }
        return saved;
    }

    @Transactional
    public void delete(Shop shop, Long id) {
        Voucher v = shop == null ? getPlatform(id) : getForShop(id, shop);
        if (v.getUsedCount() > 0) {
            throw new BusinessException("Voucher đã được sử dụng nên chỉ có thể tắt, không thể xóa");
        }
        voucherRepository.delete(v);
    }

    @Transactional
    public void toggle(Shop shop, Long id) {
        Voucher v = shop == null ? getPlatform(id) : getForShop(id, shop);
        v.setActive(!v.isActive());
    }

    // ---------- Áp dụng khi thanh toán ----------

    /**
     * Kiểm tra mã voucher cho giỏ hàng hiện tại.
     *
     * @param subtotalByShop tổng tiền hàng từng shop trong giỏ
     * @return voucher hợp lệ
     * @throws BusinessException kèm lý do nếu không dùng được
     */
    @Transactional(readOnly = true, noRollbackFor = BusinessException.class)
    public Voucher validate(String code, User user, Map<Shop, BigDecimal> subtotalByShop) {
        if (code == null || code.isBlank()) throw new BusinessException("Vui lòng nhập mã giảm giá");
        Voucher v = voucherRepository.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new BusinessException("Mã giảm giá không tồn tại"));
        if (!v.isActive()) throw new BusinessException("Mã giảm giá đã bị vô hiệu hóa");
        if (v.isNotStarted()) throw new BusinessException("Mã giảm giá chưa đến thời gian áp dụng");
        if (v.isExpired()) throw new BusinessException("Mã giảm giá đã hết hạn");
        if (v.getRemaining() <= 0) throw new BusinessException("Mã giảm giá đã hết lượt sử dụng");
        if (orderRepository.countVoucherUsage(user, v.getCode()) >= v.getPerUserLimit()) {
            throw new BusinessException("Bạn đã dùng hết lượt cho mã này");
        }
        BigDecimal base;
        if (v.isPlatform()) {
            base = subtotalByShop.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        } else {
            base = subtotalByShop.entrySet().stream()
                    .filter(e -> e.getKey().getId().equals(v.getShop().getId()))
                    .map(Map.Entry::getValue).findFirst()
                    .orElseThrow(() -> new BusinessException("Mã này chỉ áp dụng cho shop " + v.getShop().getName()));
        }
        if (base.compareTo(v.getMinOrderValue()) < 0) {
            throw new BusinessException("Đơn hàng chưa đạt giá trị tối thiểu " + formatMoney(v.getMinOrderValue())
                    + (v.isPlatform() ? "" : " cho shop " + v.getShop().getName()));
        }
        return v;
    }

    @Transactional
    public void consume(Voucher voucher) {
        voucher.setUsedCount(voucher.getUsedCount() + 1);
        voucherRepository.save(voucher);
    }

    @Transactional
    public void release(String code) {
        if (code == null) return;
        voucherRepository.findByCodeIgnoreCase(code).ifPresent(v -> {
            if (v.getUsedCount() > 0) v.setUsedCount(v.getUsedCount() - 1);
        });
    }

    private static String formatMoney(BigDecimal v) {
        return String.format("%,d", v.longValue()).replace(',', '.') + "₫";
    }
}
