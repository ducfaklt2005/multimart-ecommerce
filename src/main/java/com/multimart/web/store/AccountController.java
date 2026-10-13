package com.multimart.web.store;

import com.multimart.dto.AddressForm;
import com.multimart.dto.PasswordForm;
import com.multimart.dto.ProfileForm;
import com.multimart.dto.TopUpForm;
import com.multimart.exception.BusinessException;
import com.multimart.model.User;
import com.multimart.repository.OrderRepository;
import com.multimart.service.*;
import com.multimart.util.VnProvinces;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AccountController {

    private final UserService userService;
    private final AddressService addressService;
    private final WishlistService wishlistService;
    private final ShopService shopService;
    private final NotificationService notificationService;
    private final CustomerWalletService customerWalletService;
    private final OrderRepository orderRepository;

    // ---------- Hồ sơ ----------

    @GetMapping("/account")
    public String profile(@ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        if (!model.containsAttribute("profileForm")) {
            ProfileForm f = new ProfileForm();
            f.setFullName(user.getFullName());
            f.setPhone(user.getPhone());
            model.addAttribute("profileForm", f);
        }
        if (!model.containsAttribute("passwordForm")) model.addAttribute("passwordForm", new PasswordForm());
        addStats(user, model);
        return "account/profile";
    }

    private void addStats(User user, Model model) {
        model.addAttribute("orderCount", orderRepository.countByCustomer(user));
        model.addAttribute("totalSpent", orderRepository.sumCustomerSpent(user));
        model.addAttribute("wishlistCount", wishlistService.count(user));
    }

    @PostMapping("/account/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileForm form, BindingResult binding,
                                @ModelAttribute(value = "currentUser", binding = false) User user, Model model, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            model.addAttribute("passwordForm", new PasswordForm());
            addStats(user, model);
            return "account/profile";
        }
        userService.updateProfile(user.getId(), form);
        ra.addFlashAttribute("success", "Cập nhật hồ sơ thành công");
        return "redirect:/account";
    }

    @PostMapping("/account/password")
    public String changePassword(@Valid @ModelAttribute("passwordForm") PasswordForm form, BindingResult binding,
                                 @ModelAttribute(value = "currentUser", binding = false) User user, Model model, RedirectAttributes ra) {
        if (!binding.hasErrors()) {
            try {
                userService.changePassword(user.getId(), form);
                ra.addFlashAttribute("success", "Đổi mật khẩu thành công");
                return "redirect:/account";
            } catch (BusinessException e) {
                binding.rejectValue("currentPassword", "invalid", e.getMessage());
            }
        }
        ProfileForm pf = new ProfileForm();
        pf.setFullName(user.getFullName());
        pf.setPhone(user.getPhone());
        model.addAttribute("profileForm", pf);
        model.addAttribute("openPassword", true);
        addStats(user, model);
        return "account/profile";
    }

    // ---------- Sổ địa chỉ ----------

    @GetMapping("/account/addresses")
    public String addresses(@ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        model.addAttribute("addresses", addressService.listFor(user));
        if (!model.containsAttribute("addressForm")) {
            AddressForm f = new AddressForm();
            f.setRecipientName(user.getFullName());
            f.setPhone(user.getPhone());
            model.addAttribute("addressForm", f);
        }
        model.addAttribute("provinces", VnProvinces.ALL);
        return "account/addresses";
    }

    @PostMapping("/account/addresses")
    public String saveAddress(@Valid @ModelAttribute("addressForm") AddressForm form, BindingResult binding,
                              @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        String back = form.getRedirect() != null && form.getRedirect().startsWith("/") ? form.getRedirect() : "/account/addresses";
        if (binding.hasErrors()) {
            ra.addFlashAttribute("org.springframework.validation.BindingResult.addressForm", binding);
            ra.addFlashAttribute("addressForm", form);
            ra.addFlashAttribute("openAddressModal", true);
            return "redirect:" + back;
        }
        addressService.save(user, form);
        ra.addFlashAttribute("success", form.getId() == null ? "Đã thêm địa chỉ mới" : "Đã cập nhật địa chỉ");
        return "redirect:" + back;
    }

    @PostMapping("/account/addresses/{id}/delete")
    public String deleteAddress(@PathVariable Long id, @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        addressService.delete(id, user);
        ra.addFlashAttribute("success", "Đã xóa địa chỉ");
        return "redirect:/account/addresses";
    }

    @PostMapping("/account/addresses/{id}/default")
    public String defaultAddress(@PathVariable Long id, @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        addressService.setDefault(id, user);
        ra.addFlashAttribute("success", "Đã đặt làm địa chỉ mặc định");
        return "redirect:/account/addresses";
    }

    // ---------- Yêu thích & theo dõi ----------

    @GetMapping("/account/wishlist")
    public String wishlist(@RequestParam(defaultValue = "0") int page,
                           @ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        model.addAttribute("page", wishlistService.page(user, PageRequest.of(page, 12)));
        return "account/wishlist";
    }

    @PostMapping("/account/wishlist/{productId}/remove")
    public String removeWishlist(@PathVariable Long productId, @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        wishlistService.remove(user, productId);
        ra.addFlashAttribute("success", "Đã bỏ khỏi danh sách yêu thích");
        return "redirect:/account/wishlist";
    }

    @GetMapping("/account/following")
    public String following(@RequestParam(defaultValue = "0") int page,
                            @ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        model.addAttribute("page", shopService.following(user, PageRequest.of(page, 12)));
        return "account/following";
    }

    @PostMapping("/account/following/{shopId}/unfollow")
    public String unfollowShop(@PathVariable Long shopId,
                               @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        shopService.toggleFollow(user, shopId);
        ra.addFlashAttribute("success", "Đã bỏ theo dõi gian hàng");
        return "redirect:/account/following";
    }

    // ---------- Thông báo ----------

    @GetMapping("/notifications")
    public String notifications(@RequestParam(defaultValue = "0") int page,
                                @ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        model.addAttribute("page", notificationService.pageFor(user, PageRequest.of(page, 15)));
        return "account/notifications";
    }

    @PostMapping("/notifications/read-all")
    public String readAll(@ModelAttribute(value = "currentUser", binding = false) User user,
                          @RequestHeader(value = "Referer", required = false) String referer,
                          RedirectAttributes ra) {
        notificationService.markAllRead(user);
        ra.addFlashAttribute("success", "Đã đánh dấu tất cả thông báo là đã đọc");
        return "redirect:" + (referer != null ? referer : "/notifications");
    }

    @GetMapping("/notifications/{id}")
    public String open(@PathVariable Long id, @ModelAttribute(value = "currentUser", binding = false) User user) {
        return "redirect:" + notificationService.markRead(id, user);
    }

    // ---------- Ví khách hàng (Ví MultiMart) ----------

    @GetMapping("/account/wallet")
    public String wallet(@RequestParam(defaultValue = "0") int page,
                         @ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        if (!model.containsAttribute("topUpForm")) {
            model.addAttribute("topUpForm", new TopUpForm());
        }
        model.addAttribute("transactions", customerWalletService.transactions(user, PageRequest.of(page, 10)));
        model.addAttribute("totalTopUp", customerWalletService.totalTopUp(user));
        model.addAttribute("totalPaid", customerWalletService.totalPaidByWallet(user));
        return "account/wallet";
    }

    @PostMapping("/account/wallet/topup")
    public String topUp(@Valid @ModelAttribute("topUpForm") TopUpForm form, BindingResult binding,
                        @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            ra.addFlashAttribute("org.springframework.validation.BindingResult.topUpForm", binding);
            ra.addFlashAttribute("topUpForm", form);
            ra.addFlashAttribute("openTopUpModal", true);
            ra.addFlashAttribute("error", binding.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/account/wallet";
        }
        try {
            customerWalletService.topUp(user, form);
            ra.addFlashAttribute("success", "Nạp tiền từ ngân hàng " + form.getBankName() + " vào Ví MultiMart thành công!");
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/account/wallet";
    }
}
