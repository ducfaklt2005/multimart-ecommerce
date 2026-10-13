package com.multimart.web.seller;

import com.multimart.model.Shop;
import com.multimart.model.enums.OrderStatus;
import com.multimart.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/seller/orders")
@RequiredArgsConstructor
public class SellerOrderController {

    private final OrderService orderService;

    @GetMapping
    public String list(@RequestParam(required = false) OrderStatus status,
                       @RequestParam(required = false) String keyword,
                       @RequestParam(defaultValue = "0") int page,
                       @ModelAttribute(value = "shop", binding = false) Shop shop, Model model) {
        model.addAttribute("status", status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("counts", orderService.shopStatusCounts(shop));
        model.addAttribute("page", orderService.pageForShop(shop, status, keyword, PageRequest.of(page, 12)));
        return "seller/orders";
    }

    @GetMapping("/{code}")
    public String detail(@PathVariable String code, @ModelAttribute(value = "shop", binding = false) Shop shop, Model model) {
        model.addAttribute("order", orderService.getForShop(code, shop));
        return "dashboard/order-detail";
    }

    @GetMapping("/{code}/invoice")
    public String invoice(@PathVariable String code, @ModelAttribute(value = "shop", binding = false) Shop shop, Model model) {
        model.addAttribute("order", orderService.getForShop(code, shop));
        return "dashboard/order-invoice";
    }

    @PostMapping("/{code}/confirm")
    public String confirm(@PathVariable String code, @ModelAttribute(value = "shop", binding = false) Shop shop, RedirectAttributes ra) {
        orderService.confirm(code, shop);
        ra.addFlashAttribute("success", "Đã xác nhận đơn #" + code);
        return "redirect:/seller/orders/" + code;
    }

    @PostMapping("/{code}/ship")
    public String ship(@PathVariable String code, @ModelAttribute(value = "shop", binding = false) Shop shop, RedirectAttributes ra) {
        orderService.ship(code, shop);
        ra.addFlashAttribute("success", "Đơn #" + code + " đã chuyển sang đang giao");
        return "redirect:/seller/orders/" + code;
    }

    @PostMapping("/{code}/deliver")
    public String deliver(@PathVariable String code, @ModelAttribute(value = "shop", binding = false) Shop shop, RedirectAttributes ra) {
        orderService.deliver(code, shop);
        ra.addFlashAttribute("success", "Đơn #" + code + " đã giao thành công");
        return "redirect:/seller/orders/" + code;
    }

    @PostMapping("/{code}/cancel")
    public String cancel(@PathVariable String code, @RequestParam(required = false) String reason,
                         @ModelAttribute(value = "shop", binding = false) Shop shop, RedirectAttributes ra) {
        orderService.cancelBySeller(code, shop, reason);
        ra.addFlashAttribute("success", "Đã hủy đơn #" + code);
        return "redirect:/seller/orders/" + code;
    }
}
