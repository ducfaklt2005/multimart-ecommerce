package com.multimart.web.admin;

import com.multimart.model.Shop;
import com.multimart.model.enums.ShopStatus;
import com.multimart.repository.OrderRepository;
import com.multimart.repository.ProductRepository;
import com.multimart.service.DashboardService;
import com.multimart.service.ShopService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/shops")
@RequiredArgsConstructor
public class AdminShopController {

    private final ShopService shopService;
    private final DashboardService dashboardService;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;

    @GetMapping
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) ShopStatus status,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);
        model.addAttribute("statuses", ShopStatus.values());
        model.addAttribute("page", shopService.search(keyword, status, PageRequest.of(page, 12)));
        return "admin/shops";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Shop shop = shopService.getById(id);
        model.addAttribute("shop", shop);
        model.addAttribute("stats", dashboardService.sellerStats(shop));
        model.addAttribute("productCount", productRepository.countByShop(shop));
        model.addAttribute("orderCount", orderRepository.countByShop(shop));
        model.addAttribute("recentOrders", dashboardService.recentOrdersOfShop(shop, 6));
        model.addAttribute("topProducts", dashboardService.topProductsOfShop(shop, 5));
        return "admin/shop-detail";
    }

    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Long id, RedirectAttributes ra) {
        shopService.approve(id);
        ra.addFlashAttribute("success", "Đã duyệt shop");
        return "redirect:/admin/shops/" + id;
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id, @RequestParam(required = false) String reason, RedirectAttributes ra) {
        shopService.reject(id, reason);
        ra.addFlashAttribute("success", "Đã từ chối hồ sơ shop");
        return "redirect:/admin/shops/" + id;
    }

    @PostMapping("/{id}/suspend")
    public String suspend(@PathVariable Long id, @RequestParam(required = false) String reason, RedirectAttributes ra) {
        shopService.suspend(id, reason);
        ra.addFlashAttribute("success", "Đã tạm khóa shop");
        return "redirect:/admin/shops/" + id;
    }

    @PostMapping("/{id}/activate")
    public String activate(@PathVariable Long id, RedirectAttributes ra) {
        shopService.activate(id);
        ra.addFlashAttribute("success", "Shop đã hoạt động trở lại");
        return "redirect:/admin/shops/" + id;
    }
}
