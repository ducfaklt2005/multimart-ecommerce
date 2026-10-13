package com.multimart.web.seller;

import com.multimart.dto.VoucherForm;
import com.multimart.model.Shop;
import com.multimart.model.enums.DiscountType;
import com.multimart.service.VoucherService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

@Controller
@RequestMapping("/seller/vouchers")
@RequiredArgsConstructor
public class SellerVoucherController {

    private final VoucherService voucherService;

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page,
                       @ModelAttribute(value = "shop", binding = false) Shop shop, Model model) {
        model.addAttribute("page", voucherService.pageForShop(shop, PageRequest.of(page, 12)));
        return "dashboard/vouchers";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        VoucherForm form = new VoucherForm();
        form.setStartAt(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));
        form.setEndAt(LocalDateTime.now().plusDays(30).truncatedTo(ChronoUnit.MINUTES));
        model.addAttribute("form", form);
        model.addAttribute("discountTypes", DiscountType.values());
        model.addAttribute("actionUrl", "/seller/vouchers");
        return "dashboard/voucher-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") VoucherForm form, BindingResult binding,
                         @ModelAttribute(value = "shop", binding = false) Shop shop, Model model, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            model.addAttribute("discountTypes", DiscountType.values());
            model.addAttribute("actionUrl", "/seller/vouchers");
            return "dashboard/voucher-form";
        }
        voucherService.save(shop, form);
        ra.addFlashAttribute("success", "Đã tạo voucher " + form.getCode().toUpperCase());
        return "redirect:/seller/vouchers";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, @ModelAttribute(value = "shop", binding = false) Shop shop, Model model) {
        model.addAttribute("form", voucherService.toForm(voucherService.getForShop(id, shop)));
        model.addAttribute("discountTypes", DiscountType.values());
        model.addAttribute("actionUrl", "/seller/vouchers/" + id);
        return "dashboard/voucher-form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") VoucherForm form, BindingResult binding,
                         @ModelAttribute(value = "shop", binding = false) Shop shop, Model model, RedirectAttributes ra) {
        form.setId(id);
        if (binding.hasErrors()) {
            model.addAttribute("discountTypes", DiscountType.values());
            model.addAttribute("actionUrl", "/seller/vouchers/" + id);
            return "dashboard/voucher-form";
        }
        voucherService.save(shop, form);
        ra.addFlashAttribute("success", "Đã cập nhật voucher");
        return "redirect:/seller/vouchers";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id, @ModelAttribute(value = "shop", binding = false) Shop shop, RedirectAttributes ra) {
        voucherService.toggle(shop, id);
        ra.addFlashAttribute("success", "Đã đổi trạng thái voucher");
        return "redirect:/seller/vouchers";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, @ModelAttribute(value = "shop", binding = false) Shop shop, RedirectAttributes ra) {
        voucherService.delete(shop, id);
        ra.addFlashAttribute("success", "Đã xóa voucher");
        return "redirect:/seller/vouchers";
    }
}
