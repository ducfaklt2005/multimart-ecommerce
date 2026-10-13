package com.multimart.web.store;

import com.multimart.dto.ProductFilter;
import com.multimart.model.Shop;
import com.multimart.model.User;
import com.multimart.security.SecurityUtils;
import com.multimart.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;
    private final ProductService productService;
    private final VoucherService voucherService;
    private final ReviewService reviewService;
    private final WishlistService wishlistService;

    @GetMapping("/shops")
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("keyword", keyword);
        model.addAttribute("page", shopService.listActive(keyword,
                PageRequest.of(page, 12, Sort.by(Sort.Direction.DESC, "soldCount", "rating"))));
        return "store/shop-list";
    }

    @GetMapping("/shops/{slug}")
    public String detail(@PathVariable String slug,
                         @ModelAttribute("filter") ProductFilter filter,
                         @ModelAttribute(value = "currentUser", binding = false) User currentUser,
                         Model model) {
        Shop shop = shopService.getPublicBySlug(slug);
        filter.setShopId(shop.getId());
        filter.setCategory(null);
        model.addAttribute("shop", shop);
        model.addAttribute("page", productService.search(filter));
        model.addAttribute("vouchers", voucherService.activeShopVouchers(shop));
        model.addAttribute("latestReviews", reviewService.latestOfShop(shop, 4));
        model.addAttribute("following", currentUser != null && shopService.isFollowing(currentUser, shop));
        model.addAttribute("isOwner", currentUser != null && shop.getOwner().getId().equals(currentUser.getId()));
        model.addAttribute("wishlistIds", wishlistService.productIds(SecurityUtils.currentUserId().orElse(null)));
        return "store/shop-detail";
    }
}
