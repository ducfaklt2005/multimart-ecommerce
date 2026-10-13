package com.multimart.web.admin;

import com.multimart.dto.CategoryForm;
import com.multimart.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/categories")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("tree", categoryService.tree());
        model.addAttribute("roots", categoryService.roots());
        if (!model.containsAttribute("form")) model.addAttribute("form", new CategoryForm());
        return "admin/categories";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("tree", categoryService.tree());
        model.addAttribute("roots", categoryService.roots());
        model.addAttribute("form", categoryService.toForm(categoryService.getById(id)));
        model.addAttribute("editing", true);
        return "admin/categories";
    }

    @PostMapping
    public String save(@Valid @ModelAttribute("form") CategoryForm form, BindingResult binding, Model model, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            model.addAttribute("tree", categoryService.tree());
            model.addAttribute("roots", categoryService.roots());
            model.addAttribute("editing", form.getId() != null);
            return "admin/categories";
        }
        categoryService.save(form);
        ra.addFlashAttribute("success", form.getId() == null ? "Đã thêm danh mục" : "Đã cập nhật danh mục");
        return "redirect:/admin/categories";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        categoryService.delete(id);
        ra.addFlashAttribute("success", "Đã xóa danh mục");
        return "redirect:/admin/categories";
    }
}
