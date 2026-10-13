package com.multimart.web.admin;

import com.multimart.model.enums.PayoutStatus;
import com.multimart.service.WalletService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/payouts")
@RequiredArgsConstructor
public class AdminPayoutController {

    private final WalletService walletService;

    @GetMapping
    public String list(@RequestParam(required = false) PayoutStatus status,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("status", status);
        model.addAttribute("statuses", PayoutStatus.values());
        model.addAttribute("page", walletService.adminPayouts(status, PageRequest.of(page, 15)));
        return "admin/payouts";
    }

    @PostMapping("/{id}/approve")
    public String approve(@PathVariable Long id, @RequestParam(required = false) String note, RedirectAttributes ra) {
        walletService.approvePayout(id, note);
        ra.addFlashAttribute("success", "Đã duyệt yêu cầu rút tiền");
        return "redirect:/admin/payouts";
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id, @RequestParam(required = false) String note, RedirectAttributes ra) {
        walletService.rejectPayout(id, note);
        ra.addFlashAttribute("success", "Đã từ chối yêu cầu rút tiền, số tiền được hoàn về ví shop");
        return "redirect:/admin/payouts";
    }
}
