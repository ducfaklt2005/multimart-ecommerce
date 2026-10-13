package com.multimart.web.admin;

import com.multimart.model.enums.ProductStatus;
import com.multimart.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/products")
@RequiredArgsConstructor
public class AdminProductController {

    private final ProductService productService;

    @GetMapping
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) ProductStatus status,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);
        model.addAttribute("statuses", ProductStatus.values());
        model.addAttribute("page", productService.adminSearch(keyword, status, PageRequest.of(page, 15)));
        return "admin/products";
    }

    @PostMapping("/{id}/ban")
    public String ban(@PathVariable Long id, @RequestParam(required = false) String reason,
                      @RequestHeader(value = "Referer", required = false) String referer, RedirectAttributes ra) {
        productService.ban(id, reason);
        ra.addFlashAttribute("success", "Đã khóa sản phẩm");
        return "redirect:" + (referer != null ? referer : "/admin/products");
    }

    @PostMapping("/{id}/unban")
    public String unban(@PathVariable Long id,
                        @RequestHeader(value = "Referer", required = false) String referer, RedirectAttributes ra) {
        productService.unban(id);
        ra.addFlashAttribute("success", "Đã mở khóa sản phẩm");
        return "redirect:" + (referer != null ? referer : "/admin/products");
    }
}
