package com.multimart.web.admin;

import com.multimart.dto.BannerForm;
import com.multimart.service.BannerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/banners")
@RequiredArgsConstructor
public class AdminBannerController {

    private final BannerService bannerService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("banners", bannerService.all());
        if (!model.containsAttribute("form")) model.addAttribute("form", new BannerForm());
        return "admin/banners";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("banners", bannerService.all());
        model.addAttribute("form", bannerService.toForm(bannerService.getById(id)));
        model.addAttribute("editing", true);
        return "admin/banners";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") BannerForm form, BindingResult binding, Model model, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            model.addAttribute("banners", bannerService.all());
            model.addAttribute("editing", form.getId() != null);
            return "admin/banners";
        }
        bannerService.save(form);
        ra.addFlashAttribute("success", form.getId() == null ? "Đã thêm banner" : "Đã cập nhật banner");
        return "redirect:/admin/banners";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        bannerService.delete(id);
        ra.addFlashAttribute("success", "Đã xóa banner");
        return "redirect:/admin/banners";
    }
}
