package com.multimart.web.admin;

import com.multimart.dto.SettingsForm;
import com.multimart.service.SettingService;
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
@RequestMapping("/admin/settings")
@RequiredArgsConstructor
public class AdminSettingsController {

    private final SettingService settingService;

    @GetMapping
    public String form(Model model) {
        if (!model.containsAttribute("form")) model.addAttribute("form", settingService.toForm());
        return "admin/settings";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") SettingsForm form, BindingResult binding, RedirectAttributes ra) {
        if (binding.hasErrors()) return "admin/settings";
        settingService.save(form);
        ra.addFlashAttribute("success", "Đã lưu cấu hình hệ thống");
        return "redirect:/admin/settings";
    }
}
