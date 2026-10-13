package com.multimart.web.seller;

import com.multimart.dto.ShopForm;
import com.multimart.model.Shop;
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

@Controller
@RequestMapping("/seller/shop")
@RequiredArgsConstructor
public class SellerShopController {

    private final ShopService shopService;

    @GetMapping
    public String settings(@ModelAttribute(value = "shop", binding = false) Shop shop, Model model) {
        if (!model.containsAttribute("form")) model.addAttribute("form", shopService.toForm(shop));
        return "seller/shop-settings";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") ShopForm form, BindingResult binding,
                       @ModelAttribute(value = "shop", binding = false) Shop shop, RedirectAttributes ra) {
        if (binding.hasErrors()) return "seller/shop-settings";
        shopService.updateSettings(shop, form);
        ra.addFlashAttribute("success", "Đã lưu thông tin shop");
        return "redirect:/seller/shop";
    }
}
