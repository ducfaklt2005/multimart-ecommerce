package com.multimart.web.seller;

import com.multimart.model.Shop;
import com.multimart.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/seller/reviews")
@RequiredArgsConstructor
public class SellerReviewController {

    private final ReviewService reviewService;

    @GetMapping
    public String list(@RequestParam(required = false) Boolean replied,
                       @RequestParam(defaultValue = "0") int page,
                       @ModelAttribute(value = "shop", binding = false) Shop shop, Model model) {
        model.addAttribute("replied", replied);
        model.addAttribute("page", reviewService.pageForShop(shop, replied, PageRequest.of(page, 10)));
        return "seller/reviews";
    }

    @PostMapping("/{id}/reply")
    public String reply(@PathVariable Long id, @RequestParam String reply,
                        @ModelAttribute(value = "shop", binding = false) Shop shop,
                        @RequestHeader(value = "Referer", required = false) String referer, RedirectAttributes ra) {
        reviewService.reply(shop, id, reply);
        ra.addFlashAttribute("success", "Đã gửi phản hồi");
        return "redirect:" + (referer != null ? referer : "/seller/reviews");
    }
}
