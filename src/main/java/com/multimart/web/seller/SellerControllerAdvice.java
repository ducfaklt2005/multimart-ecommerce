package com.multimart.web.seller;

import com.multimart.exception.BusinessException;
import com.multimart.model.Shop;
import com.multimart.model.enums.OrderStatus;
import com.multimart.repository.OrderRepository;
import com.multimart.security.SecurityUtils;
import com.multimart.service.ReviewService;
import com.multimart.service.ShopService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;

/**
 * Nạp shop của người bán hiện tại cho mọi trang /seller/**; nếu shop chưa được duyệt thì chuyển về trang đăng ký.
 */
@ControllerAdvice(basePackages = "com.multimart.web.seller")
@RequiredArgsConstructor
public class SellerControllerAdvice {

    private final ShopService shopService;
    private final OrderRepository orderRepository;
    private final ReviewService reviewService;

    public static class ShopNotActiveException extends RuntimeException {
        public ShopNotActiveException(String message) {
            super(message);
        }
    }

    @ModelAttribute(value = "shop", binding = false)
    public Shop shop() {
        Long userId = SecurityUtils.currentUserId().orElseThrow(() -> new ShopNotActiveException("Vui lòng đăng nhập"));
        try {
            return shopService.requireActiveShop(userId);
        } catch (BusinessException e) {
            throw new ShopNotActiveException(e.getMessage());
        }
    }

    @ModelAttribute("sellerPendingOrders")
    public long pendingOrders(@ModelAttribute(value = "shop", binding = false) Shop shop) {
        return shop == null ? 0 : orderRepository.countByShopAndStatus(shop, OrderStatus.PENDING);
    }

    @ModelAttribute("sellerUnrepliedReviews")
    public long unrepliedReviews(@ModelAttribute(value = "shop", binding = false) Shop shop) {
        return shop == null ? 0 : reviewService.countUnreplied(shop);
    }

    @ExceptionHandler(ShopNotActiveException.class)
    public ModelAndView handleNotActive(ShopNotActiveException ex, HttpServletRequest request) {
        FlashMap flashMap = RequestContextUtils.getOutputFlashMap(request);
        if (flashMap != null) flashMap.put("error", ex.getMessage());
        return new ModelAndView("redirect:/seller/register");
    }
}
