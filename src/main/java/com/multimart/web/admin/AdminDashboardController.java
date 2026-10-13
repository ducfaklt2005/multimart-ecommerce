package com.multimart.web.admin;

import com.multimart.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminDashboardController {

    private final DashboardService dashboardService;

    @GetMapping({"", "/", "/dashboard"})
    public String dashboard(Model model) {
        model.addAttribute("stats", dashboardService.adminStats());
        model.addAttribute("dailyChart", dashboardService.adminDailyChart(14));
        model.addAttribute("monthlyChart", dashboardService.adminMonthlyChart(12));
        model.addAttribute("statusBreakdown", dashboardService.orderStatusBreakdown());
        model.addAttribute("topProducts", dashboardService.topProducts(5));
        model.addAttribute("topShops", dashboardService.topShops(5));
        model.addAttribute("recentOrders", dashboardService.recentOrders(8));
        return "admin/dashboard";
    }
}
