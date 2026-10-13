package com.multimart.web.seller;

import com.multimart.dto.PayoutForm;
import com.multimart.model.Shop;
import com.multimart.repository.OrderRepository;
import com.multimart.service.WalletService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/seller/wallet")
@RequiredArgsConstructor
public class SellerWalletController {

    private final WalletService walletService;
    private final OrderRepository orderRepository;

    @GetMapping
    public String wallet(@RequestParam(defaultValue = "0") int page,
                         @RequestParam(defaultValue = "0") int ppage,
                         @ModelAttribute(value = "shop", binding = false) Shop shop, Model model) {
        model.addAttribute("transactions", walletService.transactions(shop, PageRequest.of(page, 10)));
        model.addAttribute("payouts", walletService.payoutsOfShop(shop, PageRequest.of(ppage, 10)));
        model.addAttribute("totalEarnings", orderRepository.sumShopEarnings(shop));
        model.addAttribute("totalWithdrawn", walletService.totalWithdrawn(shop));
        model.addAttribute("hasPending", walletService.hasPendingPayout(shop));
        if (!model.containsAttribute("payoutForm")) model.addAttribute("payoutForm", new PayoutForm());
        return "seller/wallet";
    }

    @PostMapping("/payout")
    public String requestPayout(@Valid @ModelAttribute("payoutForm") PayoutForm form, BindingResult binding,
                                @ModelAttribute(value = "shop", binding = false) Shop shop, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            ra.addFlashAttribute("error", binding.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/seller/wallet";
        }
        walletService.requestPayout(shop, form);
        ra.addFlashAttribute("success", "Đã gửi yêu cầu rút tiền, admin sẽ xử lý sớm");
        return "redirect:/seller/wallet";
    }
}
