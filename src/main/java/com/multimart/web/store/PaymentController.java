package com.multimart.web.store;

import com.multimart.model.Order;
import com.multimart.model.User;
import com.multimart.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

/**
 * Cổng thanh toán trực tuyến VietPay (tạo mã QR thanh toán trực tuyến cho đơn hàng).
 */
@Controller
@RequestMapping("/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final OrderService orderService;

    @GetMapping("/{group}")
    public String gateway(@PathVariable String group, @ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        List<Order> orders = orderService.groupForCustomer(group, user);
        List<Order> awaiting = orders.stream().filter(Order::isAwaitingOnlinePayment).toList();
        if (awaiting.isEmpty()) return "redirect:/checkout/success?group=" + group;
        BigDecimal amount = awaiting.stream().map(Order::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        String txCode = "VP" + group.substring(0, Math.min(10, group.length())).toUpperCase();
        model.addAttribute("orders", awaiting);
        model.addAttribute("group", group);
        model.addAttribute("txCode", txCode);
        model.addAttribute("amount", amount);
        return "store/payment";
    }

    @PostMapping("/{group}/confirm")
    public String confirm(@PathVariable String group, @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        orderService.payGroup(group, user);
        ra.addFlashAttribute("success", "Quét mã QR VietPay thanh toán thành công! Shop sẽ sớm xác nhận đơn hàng của bạn.");
        return "redirect:/checkout/success?group=" + group;
    }

    @PostMapping("/{group}/cancel")
    public String cancel(@PathVariable String group, @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        orderService.cancelGroupPayment(group, user);
        ra.addFlashAttribute("error", "Bạn đã hủy thanh toán VietPay QR. Các đơn hàng chưa thanh toán đã bị hủy.");
        return "redirect:/orders";
    }
}
