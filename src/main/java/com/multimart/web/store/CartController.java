package com.multimart.web.store;

import com.multimart.model.User;
import com.multimart.service.CartService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public String view(@ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        model.addAttribute("cart", cartService.view(user));
        return "store/cart";
    }

    /** Thêm vào giỏ bằng form thường (không cần JS). buyNow=true sẽ chuyển thẳng tới thanh toán. */
    @PostMapping("/add")
    public String add(@ModelAttribute(value = "currentUser", binding = false) User user,
                      @RequestParam Long productId,
                      @RequestParam(defaultValue = "1") int quantity,
                      @RequestParam(defaultValue = "false") boolean buyNow,
                      @RequestHeader(value = "Referer", required = false) String referer,
                      RedirectAttributes ra) {
        cartService.add(user, productId, quantity);
        if (buyNow) return "redirect:/checkout";
        ra.addFlashAttribute("success", "Đã thêm sản phẩm vào giỏ hàng");
        return "redirect:" + (referer != null ? referer : "/cart");
    }

    @PostMapping("/update")
    public String update(@ModelAttribute(value = "currentUser", binding = false) User user,
                         @RequestParam Long itemId, @RequestParam int quantity) {
        cartService.updateQuantity(user, itemId, quantity);
        return "redirect:/cart";
    }

    @PostMapping("/remove")
    public String remove(@ModelAttribute(value = "currentUser", binding = false) User user, @RequestParam Long itemId, RedirectAttributes ra) {
        cartService.remove(user, itemId);
        ra.addFlashAttribute("success", "Đã xóa sản phẩm khỏi giỏ hàng");
        return "redirect:/cart";
    }

    @PostMapping("/clear")
    public String clear(@ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        cartService.clear(user);
        ra.addFlashAttribute("success", "Đã xóa toàn bộ giỏ hàng");
        return "redirect:/cart";
    }
}
