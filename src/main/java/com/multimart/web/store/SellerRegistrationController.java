package com.multimart.web.store;

import com.multimart.dto.ShopForm;
import com.multimart.model.Shop;
import com.multimart.model.User;
import com.multimart.model.enums.ShopStatus;
import com.multimart.service.ShopService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional;

/**
 * Đăng ký kênh bán hàng. Người dùng đã đăng nhập gửi hồ sơ, admin duyệt.
 */
@Controller
@RequestMapping("/seller/register")
@RequiredArgsConstructor
public class SellerRegistrationController {

    private final ShopService shopService;

    @GetMapping
    public String page(@ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        Optional<Shop> existing = shopService.findByOwnerId(user.getId());
        if (existing.isPresent()) {
            Shop shop = existing.get();
            if (shop.getStatus() == ShopStatus.ACTIVE) return "redirect:/seller/dashboard";
            model.addAttribute("shop", shop);
            if (shop.getStatus() == ShopStatus.REJECTED && !model.containsAttribute("form")) {
                model.addAttribute("form", shopService.toForm(shop));
            }
            return "store/seller-register";
        }
        if (!model.containsAttribute("form")) {
            ShopForm form = new ShopForm();
            form.setPhone(user.getPhone());
            form.setEmail(user.getEmail());
            model.addAttribute("form", form);
        }
        return "store/seller-register";
    }

    @PostMapping
    public String submit(@Valid @ModelAttribute("form") ShopForm form, BindingResult binding,
                         @ModelAttribute(value = "currentUser", binding = false) User user, Model model, RedirectAttributes ra) {
        if (!form.isAgree()) binding.rejectValue("agree", "required", "Bạn cần đồng ý với chính sách người bán");
        if (binding.hasErrors()) {
            shopService.findByOwnerId(user.getId()).ifPresent(s -> model.addAttribute("shop", s));
            return "store/seller-register";
        }
        shopService.register(user, form);
        ra.addFlashAttribute("success", "Đã gửi hồ sơ đăng ký. Chúng tôi sẽ duyệt trong thời gian sớm nhất!");
        return "redirect:/seller/register";
    }
}
