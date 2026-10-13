package com.multimart.web.store;

import com.multimart.service.BannerService;
import com.multimart.service.ProductService;
import com.multimart.service.ShopService;
import com.multimart.service.VoucherService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final BannerService bannerService;
    private final ProductService productService;
    private final ShopService shopService;
    private final VoucherService voucherService;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("banners", bannerService.activeBanners());
        model.addAttribute("flashSale", productService.section("discount", true, 10));
        model.addAttribute("featured", productService.featured(8));
        model.addAttribute("newest", productService.section("newest", false, 12));
        model.addAttribute("bestSellers", productService.section("best_selling", false, 8));
        model.addAttribute("topShops", shopService.featured(6));
        model.addAttribute("vouchers", voucherService.activePlatformVouchers(4));
        return "store/home";
    }

    @GetMapping("/vouchers")
    public String vouchers(Model model) {
        model.addAttribute("vouchers", voucherService.activePlatformVouchers(50));
        return "store/vouchers";
    }

    @GetMapping("/about")
    public String about() {
        return "store/about";
    }
}
