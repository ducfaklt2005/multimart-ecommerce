package com.multimart.web;

import com.multimart.model.Category;
import com.multimart.model.Shop;
import com.multimart.model.User;
import com.multimart.security.CustomUserDetails;
import com.multimart.security.SecurityUtils;
import com.multimart.service.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Dữ liệu dùng chung cho mọi view: người dùng hiện tại, số lượng giỏ hàng, thông báo, menu danh mục...
 */
@ControllerAdvice(basePackages = "com.multimart.web")
@RequiredArgsConstructor
public class GlobalModelAttributes {

    private final UserService userService;
    private final CartService cartService;
    private final NotificationService notificationService;
    private final CategoryService categoryService;
    private final SettingService settingService;
    private final ShopService shopService;

    @ModelAttribute(value = "currentUser", binding = false)
    public User currentUser() {
        Optional<CustomUserDetails> details = SecurityUtils.currentUser();
        if (details.isEmpty()) return null;
        try {
            return userService.getById(details.get().getId());
        } catch (RuntimeException e) {
            return null;
        }
    }

    @ModelAttribute("cartCount")
    public int cartCount() {
        return SecurityUtils.currentUserId().map(cartService::count).orElse(0);
    }

    @ModelAttribute("unreadNotifications")
    public long unreadNotifications(@ModelAttribute(value = "currentUser", binding = false) User user) {
        return user == null ? 0 : notificationService.unreadCount(user);
    }

    @ModelAttribute("latestNotifications")
    public List<com.multimart.model.Notification> latestNotifications(@ModelAttribute(value = "currentUser", binding = false) User user) {
        return user == null ? List.of() : notificationService.latest(user);
    }

    @ModelAttribute("menuCategories")
    public List<Category> menuCategories() {
        return categoryService.menu();
    }

    @ModelAttribute("siteName")
    public String siteName() {
        return settingService.getSiteName();
    }

    @ModelAttribute("siteHotline")
    public String siteHotline() {
        return settingService.get(SettingService.HOTLINE);
    }

    @ModelAttribute("siteEmail")
    public String siteEmail() {
        return settingService.get(SettingService.SUPPORT_EMAIL);
    }

    @ModelAttribute("siteAddress")
    public String siteAddress() {
        return settingService.get(SettingService.ADDRESS);
    }

    @ModelAttribute("freeShipThreshold")
    public java.math.BigDecimal freeShipThreshold() {
        return settingService.getFreeShipThreshold();
    }

    /** Shop của người dùng hiện tại (nếu có) để hiển thị link "Kênh người bán". */
    @ModelAttribute("myShop")
    public Shop myShop(@ModelAttribute(value = "currentUser", binding = false) User user) {
        return user == null ? null : shopService.findByOwnerId(user.getId()).orElse(null);
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }

    /**
     * Tiền tố URL phân trang: giữ nguyên các tham số lọc hiện tại, bỏ tham số page.
     * Ví dụ: /products?keyword=abc&sort=newest&  -> fragment nối thêm "page=2".
     */
    @ModelAttribute("pagingBase")
    public String pagingBase(HttpServletRequest request) {
        String query = request.getQueryString();
        String base = request.getRequestURI();
        if (query == null || query.isBlank()) return base + "?";
        String kept = Arrays.stream(query.split("&"))
                .filter(p -> !p.startsWith("page=") && !p.isBlank())
                .collect(Collectors.joining("&"));
        return kept.isBlank() ? base + "?" : base + "?" + kept + "&";
    }
}
