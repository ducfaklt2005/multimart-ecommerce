package com.multimart.web.store;

import com.multimart.dto.ProductFilter;
import com.multimart.model.Category;
import com.multimart.model.Product;
import com.multimart.model.User;
import com.multimart.security.SecurityUtils;
import com.multimart.service.*;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class ProductController {

    private static final String RECENT_KEY = "recentlyViewed";

    private final ProductService productService;
    private final CategoryService categoryService;
    private final ReviewService reviewService;
    private final ShopService shopService;
    private final VoucherService voucherService;
    private final WishlistService wishlistService;

    @GetMapping("/products")
    public String list(@ModelAttribute("filter") ProductFilter filter, Model model) {
        return renderList(filter, model);
    }

    @GetMapping("/categories/{slug}")
    public String category(@PathVariable String slug, @ModelAttribute("filter") ProductFilter filter, Model model) {
        filter.setCategory(slug);
        return renderList(filter, model);
    }

    private String renderList(ProductFilter filter, Model model) {
        Category category = null;
        if (filter.getCategory() != null && !filter.getCategory().isBlank()) {
            category = categoryService.getBySlug(filter.getCategory());
        }
        Page<Product> page = productService.search(filter);
        model.addAttribute("page", page);
        model.addAttribute("category", category);
        model.addAttribute("subCategories", category == null ? List.of()
                : (category.getParent() == null ? category.getChildren() : category.getParent().getChildren()));
        model.addAttribute("wishlistIds", wishlistService.productIds(SecurityUtils.currentUserId().orElse(null)));
        return "store/product-list";
    }

    @GetMapping("/products/{slug}")
    public String detail(@PathVariable String slug,
                         @RequestParam(required = false) Integer rating,
                         @RequestParam(defaultValue = "0") int rpage,
                         @ModelAttribute(value = "currentUser", binding = false) User currentUser,
                         HttpSession session, Model model) {
        Product product = productService.getPublicBySlug(slug);
        productService.recordView(product.getId());

        model.addAttribute("product", product);
        model.addAttribute("shop", product.getShop());
        model.addAttribute("related", productService.related(product, 8));
        model.addAttribute("reviews", reviewService.pageForProduct(product, rating, PageRequest.of(rpage, 5)));
        model.addAttribute("ratingFilter", rating);
        model.addAttribute("distribution", reviewService.distribution(product));
        model.addAttribute("shopVouchers", voucherService.activeShopVouchers(product.getShop()));
        model.addAttribute("following", currentUser != null && shopService.isFollowing(currentUser, product.getShop()));
        model.addAttribute("wishlisted", currentUser != null
                && wishlistService.productIds(currentUser.getId()).contains(product.getId()));
        model.addAttribute("isOwner", currentUser != null
                && product.getShop().getOwner().getId().equals(currentUser.getId()));

        // Sản phẩm đã xem gần đây (lưu trong session)
        List<Long> recent = recentIds(session);
        List<Long> others = new ArrayList<>(recent);
        others.remove(product.getId());
        model.addAttribute("recentlyViewed", productService.findActiveByIds(others.stream().limit(6).toList()));
        recent.remove(product.getId());
        recent.add(0, product.getId());
        if (recent.size() > 12) recent.subList(12, recent.size()).clear();
        session.setAttribute(RECENT_KEY, recent);
        return "store/product-detail";
    }

    @SuppressWarnings("unchecked")
    private List<Long> recentIds(HttpSession session) {
        Object v = session.getAttribute(RECENT_KEY);
        return v instanceof List<?> list ? new ArrayList<>((List<Long>) list) : new ArrayList<>();
    }
}
