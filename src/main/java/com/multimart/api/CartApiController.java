package com.multimart.api;

import com.multimart.model.User;
import com.multimart.security.SecurityUtils;
import com.multimart.service.CartService;
import com.multimart.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartApiController {

    private final CartService cartService;
    private final UserService userService;

    public record AddRequest(Long productId, Integer quantity) {
    }

    @PostMapping("/add")
    public Map<String, Object> add(@RequestBody AddRequest req) {
        User user = userService.getById(SecurityUtils.currentUserId().orElseThrow());
        cartService.add(user, req.productId(), req.quantity() == null ? 1 : req.quantity());
        return Map.of("success", true, "message", "Đã thêm vào giỏ hàng", "cartCount", cartService.count(user.getId()));
    }

    @GetMapping("/count")
    public Map<String, Object> count() {
        return Map.of("cartCount", SecurityUtils.currentUserId().map(cartService::count).orElse(0));
    }
}
