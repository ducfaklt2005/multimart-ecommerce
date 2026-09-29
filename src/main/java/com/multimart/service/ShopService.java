package com.multimart.service;

import com.multimart.dto.ShopForm;
import com.multimart.exception.BusinessException;
import com.multimart.exception.NotFoundException;
import com.multimart.model.Shop;
import com.multimart.model.ShopFollow;
import com.multimart.model.User;
import com.multimart.model.enums.NotificationType;
import com.multimart.model.enums.ProductStatus;
import com.multimart.model.enums.Role;
import com.multimart.model.enums.ShopStatus;
import com.multimart.repository.ProductRepository;
import com.multimart.repository.ShopFollowRepository;
import com.multimart.repository.ShopRepository;
import com.multimart.repository.UserRepository;
import com.multimart.util.SlugUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ShopService {

    private final ShopRepository shopRepository;
    private final ShopFollowRepository shopFollowRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;

    // ---------- Truy vấn ----------

    @Transactional(readOnly = true)
    public Shop getById(Long id) {
        return shopRepository.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy shop"));
    }

    /** Shop công khai (đang hoạt động) theo slug. */
    @Transactional(readOnly = true)
    public Shop getPublicBySlug(String slug) {
        return shopRepository.findBySlug(slug)
                .filter(Shop::isActive)
                .orElseThrow(() -> new NotFoundException("Shop không tồn tại hoặc đang tạm khóa"));
    }

    @Transactional(readOnly = true)
    public Optional<Shop> findByOwnerId(Long userId) {
        return shopRepository.findByOwnerId(userId);
    }

    /** Shop đang hoạt động của người bán hiện tại; ném lỗi nếu chưa có / chưa được duyệt. */
    @Transactional(readOnly = true)
    public Shop requireActiveShop(Long userId) {
        Shop shop = shopRepository.findByOwnerId(userId)
                .orElseThrow(() -> new BusinessException("Bạn chưa đăng ký kênh bán hàng"));
        if (!shop.isActive()) throw new BusinessException("Shop của bạn chưa được duyệt hoặc đang bị tạm khóa");
        return shop;
    }

    @Transactional(readOnly = true)
    public Page<Shop> listActive(String keyword, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return shopRepository.searchActive(kw, pageable);
    }

    @Transactional(readOnly = true)
    public List<Shop> featured(int limit) {
        return shopRepository.findByStatus(ShopStatus.ACTIVE,
                PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "soldCount", "rating")));
    }

    @Transactional(readOnly = true)
    public List<Shop> suggest(String keyword, int limit) {
        return shopRepository.suggest(keyword, PageRequest.of(0, limit));
    }

    // ---------- Đăng ký / cập nhật ----------

    public ShopForm toForm(Shop s) {
        ShopForm f = new ShopForm();
        f.setName(s.getName());
        f.setDescription(s.getDescription());
        f.setPhone(s.getPhone());
        f.setEmail(s.getEmail());
        f.setAddress(s.getAddress());
        f.setBankName(s.getBankName());
        f.setBankAccountNumber(s.getBankAccountNumber());
        f.setBankAccountName(s.getBankAccountName());
        return f;
    }

    /** Đăng ký shop mới (hoặc nộp lại hồ sơ nếu trước đó bị từ chối). */
    @Transactional
    public Shop register(User owner, ShopForm form) {
        Optional<Shop> existing = shopRepository.findByOwner(owner);
        Shop shop;
        if (existing.isPresent()) {
            shop = existing.get();
            if (shop.getStatus() != ShopStatus.REJECTED) {
                throw new BusinessException("Bạn đã đăng ký kênh bán hàng rồi");
            }
            shop.setStatus(ShopStatus.PENDING);
            shop.setRejectReason(null);
        } else {
            shop = new Shop();
            shop.setOwner(owner);
            shop.setStatus(ShopStatus.PENDING);
            shop.setSlug(SlugUtil.uniqueSlug(form.getName(), shopRepository::existsBySlug));
        }
        applyForm(shop, form);
        Shop saved = shopRepository.save(shop);
        notificationService.notify(owner, NotificationType.SHOP, "Đã tiếp nhận hồ sơ mở shop",
                "Hồ sơ đăng ký shop \"" + saved.getName() + "\" của bạn đang chờ Quản trị viên xét duyệt.",
                "/seller/register");
        for (User admin : userRepository.findByRole(Role.ADMIN)) {
            notificationService.notify(admin, NotificationType.SHOP, "Yêu cầu mở shop mới",
                    owner.getFullName() + " vừa đăng ký shop \"" + saved.getName() + "\", cần duyệt.",
                    "/admin/shops/" + saved.getId());
        }
        return saved;
    }

    @Transactional
    public Shop updateSettings(Shop shop, ShopForm form) {
        applyForm(shop, form);
        Shop saved = shopRepository.save(shop);
        notificationService.notify(saved.getOwner(), NotificationType.SHOP, "Cập nhật thông tin shop",
                "Thông tin cài đặt và tài khoản ngân hàng của shop \"" + saved.getName() + "\" đã được lưu.",
                "/seller/shop");
        return saved;
    }

    private void applyForm(Shop shop, ShopForm form) {
        shop.setName(form.getName().trim());
        shop.setDescription(trimToNull(form.getDescription()));
        shop.setPhone(form.getPhone().trim());
        shop.setEmail(trimToNull(form.getEmail()));
        shop.setAddress(form.getAddress().trim());
        shop.setBankName(trimToNull(form.getBankName()));
        shop.setBankAccountNumber(trimToNull(form.getBankAccountNumber()));
        shop.setBankAccountName(trimToNull(form.getBankAccountName()));
        if (!FileStorageService.isEmpty(form.getLogo())) {
            String old = shop.getLogo();
            shop.setLogo(fileStorageService.store(form.getLogo(), "shops"));
            fileStorageService.delete(old);
        }
        if (!FileStorageService.isEmpty(form.getBanner())) {
            String old = shop.getBanner();
            shop.setBanner(fileStorageService.store(form.getBanner(), "shops"));
            fileStorageService.delete(old);
        }
    }

    // ---------- Admin ----------

    @Transactional(readOnly = true)
    public Page<Shop> search(String keyword, ShopStatus status, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return shopRepository.search(kw, status, pageable);
    }

    @Transactional(readOnly = true)
    public long countByStatus(ShopStatus status) {
        return shopRepository.countByStatus(status);
    }

    @Transactional(readOnly = true)
    public long countAll() {
        return shopRepository.count();
    }

    @Transactional
    public void approve(Long shopId) {
        Shop shop = getById(shopId);
        if (shop.getStatus() != ShopStatus.PENDING) throw new BusinessException("Shop không ở trạng thái chờ duyệt");
        shop.setStatus(ShopStatus.ACTIVE);
        shop.setApprovedAt(LocalDateTime.now());
        shop.setRejectReason(null);
        userService.grantRole(shop.getOwner(), Role.SELLER);
        notificationService.notify(shop.getOwner(), NotificationType.SHOP, "Shop đã được duyệt 🎉",
                "Shop \"" + shop.getName() + "\" đã được phê duyệt. Hãy bắt đầu đăng bán sản phẩm!",
                "/seller/dashboard");
    }

    @Transactional
    public void reject(Long shopId, String reason) {
        Shop shop = getById(shopId);
        if (shop.getStatus() != ShopStatus.PENDING) throw new BusinessException("Shop không ở trạng thái chờ duyệt");
        shop.setStatus(ShopStatus.REJECTED);
        shop.setRejectReason(trimToNull(reason));
        notificationService.notify(shop.getOwner(), NotificationType.SHOP, "Hồ sơ shop bị từ chối",
                "Shop \"" + shop.getName() + "\" chưa được duyệt" + (reason == null || reason.isBlank() ? "." : ": " + reason),
                "/seller/register");
    }

    @Transactional
    public void suspend(Long shopId, String reason) {
        Shop shop = getById(shopId);
        if (shop.getStatus() != ShopStatus.ACTIVE) throw new BusinessException("Chỉ có thể tạm khóa shop đang hoạt động");
        shop.setStatus(ShopStatus.SUSPENDED);
        shop.setRejectReason(trimToNull(reason));
        notificationService.notify(shop.getOwner(), NotificationType.SHOP, "Shop bị tạm khóa",
                "Shop \"" + shop.getName() + "\" đã bị tạm khóa" + (reason == null || reason.isBlank() ? "." : ": " + reason),
                "/seller/register");
    }

    @Transactional
    public void activate(Long shopId) {
        Shop shop = getById(shopId);
        if (shop.getStatus() != ShopStatus.SUSPENDED) throw new BusinessException("Shop không ở trạng thái tạm khóa");
        shop.setStatus(ShopStatus.ACTIVE);
        shop.setRejectReason(null);
        userService.grantRole(shop.getOwner(), Role.SELLER);
        notificationService.notify(shop.getOwner(), NotificationType.SHOP, "Shop đã được mở khóa",
                "Shop \"" + shop.getName() + "\" đã hoạt động trở lại.", "/seller/dashboard");
    }

    // ---------- Theo dõi ----------

    @Transactional(readOnly = true)
    public boolean isFollowing(User user, Shop shop) {
        return user != null && shopFollowRepository.existsByUserAndShop(user, shop);
    }

    /** @return true nếu vừa theo dõi, false nếu vừa bỏ theo dõi. */
    @Transactional
    public boolean toggleFollow(User user, Long shopId) {
        Shop shop = getById(shopId);
        if (shop.getOwner().getId().equals(user.getId())) throw new BusinessException("Bạn không thể theo dõi shop của chính mình");
        Optional<ShopFollow> existing = shopFollowRepository.findByUserAndShop(user, shop);
        boolean following;
        if (existing.isPresent()) {
            shopFollowRepository.delete(existing.get());
            following = false;
        } else {
            ShopFollow f = new ShopFollow();
            f.setUser(user);
            f.setShop(shop);
            shopFollowRepository.save(f);
            following = true;
        }
        shop.setFollowerCount(Math.max(0, shop.getFollowerCount() + (following ? 1 : -1)));
        shopRepository.save(shop);
        if (following) {
            notificationService.notify(shop.getOwner(), NotificationType.SHOP, "Người theo dõi mới",
                    user.getFullName() + " vừa theo dõi gian hàng \"" + shop.getName() + "\" của bạn.", "/seller/dashboard");
        }
        return following;
    }

    @Transactional(readOnly = true)
    public Page<ShopFollow> following(User user, Pageable pageable) {
        return shopFollowRepository.findByUser(user, pageable);
    }

    @Transactional(readOnly = true)
    public List<User> followers(Shop shop) {
        return shopFollowRepository.findFollowers(shop);
    }

    // ---------- Thống kê ----------

    @Transactional
    public void refreshProductCount(Shop shop) {
        shop.setProductCount((int) productRepository.countByShopAndStatus(shop, ProductStatus.ACTIVE));
        shopRepository.save(shop);
    }

    private static String trimToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
