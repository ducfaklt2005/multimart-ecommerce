package com.multimart.web.admin;

import com.multimart.dto.VoucherForm;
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
@RequestMapping("/admin/vouchers")
@RequiredArgsConstructor
public class AdminVoucherController {

    private final VoucherService voucherService;

    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", voucherService.pagePlatform(PageRequest.of(page, 12)));
        return "dashboard/vouchers";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        VoucherForm form = new VoucherForm();
        form.setStartAt(LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES));
        form.setEndAt(LocalDateTime.now().plusDays(30).truncatedTo(ChronoUnit.MINUTES));
        model.addAttribute("form", form);
        model.addAttribute("discountTypes", DiscountType.values());
        model.addAttribute("actionUrl", "/admin/vouchers");
        return "dashboard/voucher-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") VoucherForm form, BindingResult binding, Model model, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            model.addAttribute("discountTypes", DiscountType.values());
            model.addAttribute("actionUrl", "/admin/vouchers");
            return "dashboard/voucher-form";
        }
        voucherService.save(null, form);
        ra.addFlashAttribute("success", "Đã tạo voucher toàn sàn " + form.getCode().toUpperCase());
        return "redirect:/admin/vouchers";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", voucherService.toForm(voucherService.getPlatform(id)));
        model.addAttribute("discountTypes", DiscountType.values());
        model.addAttribute("actionUrl", "/admin/vouchers/" + id);
        return "dashboard/voucher-form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") VoucherForm form, BindingResult binding,
                         Model model, RedirectAttributes ra) {
        form.setId(id);
        if (binding.hasErrors()) {
            model.addAttribute("discountTypes", DiscountType.values());
            model.addAttribute("actionUrl", "/admin/vouchers/" + id);
            return "dashboard/voucher-form";
        }
        voucherService.save(null, form);
        ra.addFlashAttribute("success", "Đã cập nhật voucher");
        return "redirect:/admin/vouchers";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes ra) {
        voucherService.toggle(null, id);
        ra.addFlashAttribute("success", "Đã đổi trạng thái voucher");
        return "redirect:/admin/vouchers";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        voucherService.delete(null, id);
        ra.addFlashAttribute("success", "Đã xóa voucher");
        return "redirect:/admin/vouchers";
    }
}
