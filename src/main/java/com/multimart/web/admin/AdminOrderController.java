package com.multimart.web.admin;

import com.multimart.model.enums.OrderStatus;
import com.multimart.service.OrderService;
import com.multimart.service.ShopService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    private final OrderService orderService;
    private final ShopService shopService;

    @GetMapping
    public String list(@RequestParam(required = false) OrderStatus status,
                       @RequestParam(required = false) Long shopId,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("status", status);
        model.addAttribute("shopId", shopId);
        model.addAttribute("keyword", keyword);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("counts", orderService.statusCounts());
        model.addAttribute("shops", shopService.search(null, null, PageRequest.of(0, 200)).getContent());
        model.addAttribute("page", orderService.adminSearch(status, shopId, keyword, PageRequest.of(page, 15)));
        return "admin/orders";
    }

    @GetMapping("/{code}")
    public String detail(@PathVariable String code, Model model) {
        model.addAttribute("order", orderService.getByCode(code));
        return "dashboard/order-detail";
    }
}
