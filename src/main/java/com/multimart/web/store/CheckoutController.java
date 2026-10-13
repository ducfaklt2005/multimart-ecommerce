package com.multimart.web.store;

import com.multimart.dto.AddressForm;
import com.multimart.dto.CheckoutForm;
import com.multimart.dto.CheckoutPreview;
import com.multimart.exception.BusinessException;
import com.multimart.model.Address;
import com.multimart.model.Order;
import com.multimart.model.Shop;
import com.multimart.model.User;
import com.multimart.model.enums.PaymentMethod;
import com.multimart.service.AddressService;
import com.multimart.service.CheckoutService;
import com.multimart.service.OrderService;
import com.multimart.service.VoucherService;
import com.multimart.util.VnProvinces;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class CheckoutController {

    private final CheckoutService checkoutService;
    private final AddressService addressService;
    private final VoucherService voucherService;
    private final OrderService orderService;

    @GetMapping("/checkout")
    public String checkout(@RequestParam(required = false) String voucher,
                           @ModelAttribute(value = "currentUser", binding = false) User user,
                           Model model, RedirectAttributes ra) {
        CheckoutPreview preview;
        try {
            preview = checkoutService.preview(user, voucher);
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/cart";
        }
        List<Address> addresses = addressService.listFor(user);
        CheckoutForm form = new CheckoutForm();
        form.setVoucherCode(voucher);
        addresses.stream().filter(Address::isDefaultAddress).findFirst()
                .or(() -> addresses.stream().findFirst())
                .ifPresent(a -> form.setAddressId(a.getId()));

        AddressForm addressForm = new AddressForm();
        addressForm.setRedirect("/checkout");
        if (user.getFullName() != null) addressForm.setRecipientName(user.getFullName());
        if (user.getPhone() != null) addressForm.setPhone(user.getPhone());

        List<Shop> shops = preview.groups().stream().map(CheckoutPreview.Group::shop).toList();
        model.addAttribute("preview", preview);
        model.addAttribute("addresses", addresses);
        model.addAttribute("form", form);
        model.addAttribute("addressForm", addressForm);
        model.addAttribute("provinces", VnProvinces.ALL);
        model.addAttribute("paymentMethods", PaymentMethod.values());
        model.addAttribute("vouchers", voucherService.usableForCheckout(shops));
        if (voucher != null && !voucher.isBlank() && !preview.voucherApplied()) {
            model.addAttribute("error", preview.voucherMessage());
        }
        return "store/checkout";
    }

    @PostMapping("/checkout")
    public String place(@Valid @ModelAttribute("form") CheckoutForm form, BindingResult binding,
                        @ModelAttribute(value = "currentUser", binding = false) User user, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            ra.addFlashAttribute("error", binding.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/checkout" + voucherParam(form.getVoucherCode());
        }
        List<Order> orders;
        try {
            orders = checkoutService.placeOrder(user, form);
        } catch (BusinessException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/checkout" + voucherParam(form.getVoucherCode());
        }
        String group = orders.get(0).getCheckoutGroup();
        if (form.getPaymentMethod() == PaymentMethod.ONLINE) {
            return "redirect:/payment/" + group;
        }
        return "redirect:/checkout/success?group=" + group;
    }

    @GetMapping("/checkout/success")
    public String success(@RequestParam String group, @ModelAttribute(value = "currentUser", binding = false) User user, Model model) {
        List<Order> orders = orderService.groupForCustomer(group, user);
        model.addAttribute("orders", orders);
        model.addAttribute("grandTotal", orders.stream().map(Order::getTotal)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add));
        return "store/checkout-success";
    }

    private static String voucherParam(String code) {
        return code == null || code.isBlank() ? "" : "?voucher=" + code.trim();
    }
}
