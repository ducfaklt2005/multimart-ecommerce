package com.multimart.web.store;

import com.multimart.dto.ReviewForm;
import com.multimart.model.Order;
import com.multimart.model.User;
import com.multimart.model.enums.OrderStatus;
import com.multimart.service.OrderService;
import com.multimart.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final ReviewService reviewService;

    @GetMapping
    public String list(@RequestParam(required = false) OrderStatus status,
                       @RequestParam(defaultValue = "0") int page,
                       @ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        model.addAttribute("status", status);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("counts", orderService.customerStatusCounts(user));
        model.addAttribute("page", orderService.pageForCustomer(user, status, PageRequest.of(page, 8)));
        return "store/orders";
    }

    @GetMapping("/{code}")
    public String detail(@PathVariable String code, @ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        Order order = orderService.getForCustomer(code, user);
        model.addAttribute("order", order);
        return "store/order-detail";
    }

    @PostMapping("/{code}/cancel")
    public String cancel(@PathVariable String code, @RequestParam(required = false) String reason,
                         @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        orderService.cancelByCustomer(code, user, reason);
        ra.addFlashAttribute("success", "Đã hủy đơn hàng #" + code);
        return "redirect:/orders/" + code;
    }

    @PostMapping("/{code}/received")
    public String received(@PathVariable String code, @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        orderService.confirmReceived(code, user);
        ra.addFlashAttribute("success", "Cảm ơn bạn! Đơn hàng đã hoàn thành, hãy đánh giá sản phẩm nhé.");
        return "redirect:/orders/" + code + "/review";
    }

    @PostMapping("/{code}/reorder")
    public String reorder(@PathVariable String code, @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        int added = orderService.reorder(code, user);
        if (added == 0) {
            ra.addFlashAttribute("error", "Các sản phẩm trong đơn hiện không còn bán");
            return "redirect:/orders/" + code;
        }
        ra.addFlashAttribute("success", "Đã thêm " + added + " sản phẩm vào giỏ hàng");
        return "redirect:/cart";
    }

    @GetMapping("/{code}/review")
    public String reviewForm(@PathVariable String code, @ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        Order order = orderService.getForCustomer(code, user);
        model.addAttribute("order", order);
        model.addAttribute("form", new ReviewForm());
        return "store/order-review";
    }

    @PostMapping("/{code}/review")
    public String review(@PathVariable String code, @Valid @ModelAttribute("form") ReviewForm form, BindingResult binding,
                         @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            ra.addFlashAttribute("error", binding.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/orders/" + code + "/review";
        }
        form.setOrderCode(code);
        reviewService.create(user, form);
        ra.addFlashAttribute("success", "Cảm ơn bạn đã đánh giá sản phẩm!");
        return "redirect:/orders/" + code + "/review";
    }
}
