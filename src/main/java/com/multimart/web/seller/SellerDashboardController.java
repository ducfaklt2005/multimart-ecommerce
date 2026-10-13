package com.multimart.web.seller;

import com.multimart.model.Shop;
import com.multimart.service.DashboardService;
import com.multimart.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/seller")
@RequiredArgsConstructor
public class SellerDashboardController {

    private final DashboardService dashboardService;
    private final ReviewService reviewService;

    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(@ModelAttribute(value = "shop", binding = false) Shop shop, Model model) {
        model.addAttribute("stats", dashboardService.sellerStats(shop));
        model.addAttribute("dailyChart", dashboardService.sellerDailyChart(shop, 14));
        model.addAttribute("monthlyChart", dashboardService.sellerMonthlyChart(shop, 12));
        model.addAttribute("statusBreakdown", dashboardService.shopOrderStatusBreakdown(shop));
        model.addAttribute("topProducts", dashboardService.topProductsOfShop(shop, 5));
        model.addAttribute("recentOrders", dashboardService.recentOrdersOfShop(shop, 8));
        model.addAttribute("lowStock", dashboardService.lowStockOfShop(shop, 5));
        model.addAttribute("latestReviews", reviewService.latestOfShop(shop, 4));
        return "seller/dashboard";
    }
}
