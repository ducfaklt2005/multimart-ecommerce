package com.multimart.api;

import com.multimart.model.User;
import com.multimart.security.SecurityUtils;
import com.multimart.service.UserService;
import com.multimart.service.WishlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/wishlist")
@RequiredArgsConstructor
public class WishlistApiController {

    private final WishlistService wishlistService;
    private final UserService userService;

    public record ToggleRequest(Long productId) {
    }

    @PostMapping("/toggle")
    public Map<String, Object> toggle(@RequestBody ToggleRequest req) {
        User user = userService.getById(SecurityUtils.currentUserId().orElseThrow());
        boolean added = wishlistService.toggle(user, req.productId());
        return Map.of("success", true, "wishlisted", added,
                "message", added ? "Đã thêm vào yêu thích" : "Đã bỏ khỏi yêu thích");
    }
}
