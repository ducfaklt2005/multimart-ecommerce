package com.multimart.web.seller;

import com.multimart.dto.ProductForm;
import com.multimart.model.Product;
import com.multimart.model.Shop;
import com.multimart.model.enums.ProductStatus;
import com.multimart.service.CategoryService;
import com.multimart.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/seller/products")
@RequiredArgsConstructor
public class SellerProductController {

    private final ProductService productService;
    private final CategoryService categoryService;

    @GetMapping
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) ProductStatus status,
                       @RequestParam(defaultValue = "0") int page,
                       @ModelAttribute(value = "shop", binding = false) Shop shop, Model model) {
        model.addAttribute("keyword", keyword);
        model.addAttribute("status", status);
        model.addAttribute("statuses", ProductStatus.values());
        model.addAttribute("page", productService.pageForShop(shop, keyword, status, PageRequest.of(page, 12)));
        return "seller/products";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new ProductForm());
        model.addAttribute("categories", categoryService.flatList());
        return "seller/product-form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") ProductForm form, BindingResult binding,
                         @ModelAttribute(value = "shop", binding = false) Shop shop, Model model, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            model.addAttribute("categories", categoryService.flatList());
            return "seller/product-form";
        }
        Product p = productService.create(shop, form);
        ra.addFlashAttribute("success", "Đã thêm sản phẩm \"" + p.getName() + "\"");
        return "redirect:/seller/products";
    }

    @GetMapping("/{id}/edit")
    public String editForm(@PathVariable Long id, @ModelAttribute(value = "shop", binding = false) Shop shop, Model model) {
        Product p = productService.getForShop(id, shop);
        model.addAttribute("product", p);
        model.addAttribute("form", productService.toForm(p));
        model.addAttribute("categories", categoryService.flatList());
        return "seller/product-form";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") ProductForm form, BindingResult binding,
                         @ModelAttribute(value = "shop", binding = false) Shop shop, Model model, RedirectAttributes ra) {
        form.setId(id);
        if (binding.hasErrors()) {
            model.addAttribute("product", productService.getForShop(id, shop));
            model.addAttribute("categories", categoryService.flatList());
            return "seller/product-form";
        }
        productService.update(shop, form);
        ra.addFlashAttribute("success", "Đã cập nhật sản phẩm");
        return "redirect:/seller/products/" + id + "/edit";
    }

    @PostMapping("/{id}/toggle")
    public String toggle(@PathVariable Long id, @ModelAttribute(value = "shop", binding = false) Shop shop,
                         @RequestHeader(value = "Referer", required = false) String referer, RedirectAttributes ra) {
        productService.toggleStatus(shop, id);
        ra.addFlashAttribute("success", "Đã đổi trạng thái sản phẩm");
        return "redirect:" + (referer != null ? referer : "/seller/products");
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, @ModelAttribute(value = "shop", binding = false) Shop shop, RedirectAttributes ra) {
        productService.delete(shop, id);
        ra.addFlashAttribute("success", "Đã xóa sản phẩm");
        return "redirect:/seller/products";
    }

    @PostMapping("/{id}/stock")
    public String stock(@PathVariable Long id, @RequestParam int stock,
                        @ModelAttribute(value = "shop", binding = false) Shop shop,
                        @RequestHeader(value = "Referer", required = false) String referer, RedirectAttributes ra) {
        productService.updateStock(shop, id, stock);
        ra.addFlashAttribute("success", "Đã cập nhật tồn kho");
        return "redirect:" + (referer != null ? referer : "/seller/products");
    }

    @PostMapping("/{id}/images/{imageId}/delete")
    public String deleteImage(@PathVariable Long id, @PathVariable Long imageId,
                              @ModelAttribute(value = "shop", binding = false) Shop shop, RedirectAttributes ra) {
        productService.deleteImage(shop, id, imageId);
        ra.addFlashAttribute("success", "Đã xóa ảnh");
        return "redirect:/seller/products/" + id + "/edit";
    }

    @PostMapping("/{id}/images/{imageId}/thumbnail")
    public String setThumbnail(@PathVariable Long id, @PathVariable Long imageId,
                               @ModelAttribute(value = "shop", binding = false) Shop shop, RedirectAttributes ra) {
        productService.setThumbnail(shop, id, imageId);
        ra.addFlashAttribute("success", "Đã đặt làm ảnh đại diện");
        return "redirect:/seller/products/" + id + "/edit";
    }
}
