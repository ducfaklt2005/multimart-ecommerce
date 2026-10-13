package com.multimart.web.admin;

import com.multimart.model.User;
import com.multimart.model.enums.Role;
import com.multimart.repository.OrderRepository;
import com.multimart.service.ShopService;
import com.multimart.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;
    private final ShopService shopService;
    private final OrderRepository orderRepository;

    @GetMapping
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) Role role,
                       @RequestParam(required = false) Boolean enabled,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("keyword", keyword);
        model.addAttribute("role", role);
        model.addAttribute("enabled", enabled);
        model.addAttribute("roles", Role.values());
        model.addAttribute("page", userService.search(keyword, role, enabled, PageRequest.of(page, 15)));
        return "admin/users";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        User user = userService.getById(id);
        model.addAttribute("user", user);
        model.addAttribute("roles", Role.values());
        model.addAttribute("shop", shopService.findByOwnerId(id).orElse(null));
        model.addAttribute("orderCount", orderRepository.countByCustomer(user));
        model.addAttribute("totalSpent", orderRepository.sumCustomerSpent(user));
        return "admin/user-detail";
    }

    @PostMapping("/{id}/enabled")
    public String setEnabled(@PathVariable Long id, @RequestParam boolean enabled,
                             @ModelAttribute(value = "currentUser", binding = false) User admin,
                             @RequestHeader(value = "Referer", required = false) String referer, RedirectAttributes ra) {
        userService.setEnabled(id, enabled, admin.getId());
        ra.addFlashAttribute("success", enabled ? "Đã mở khóa tài khoản" : "Đã khóa tài khoản");
        return "redirect:" + (referer != null ? referer : "/admin/users");
    }

    @PostMapping("/{id}/roles")
    public String setRoles(@PathVariable Long id, @RequestParam(required = false) List<Role> roles,
                           @ModelAttribute(value = "currentUser", binding = false) User admin, RedirectAttributes ra) {
        Set<Role> set = roles == null ? new HashSet<>() : new HashSet<>(roles);
        userService.updateRoles(id, set, admin.getId());
        ra.addFlashAttribute("success", "Đã cập nhật vai trò");
        return "redirect:/admin/users/" + id;
    }
}
