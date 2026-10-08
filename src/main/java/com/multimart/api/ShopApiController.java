package com.multimart.api;

import com.multimart.model.User;
import com.multimart.security.SecurityUtils;
import com.multimart.service.ShopService;
import com.multimart.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/shops")
@RequiredArgsConstructor
public class ShopApiController {

    private final ShopService shopService;
    private final UserService userService;

    @PostMapping("/{id}/follow")
    public Map<String, Object> follow(@PathVariable Long id) {
        User user = userService.getById(SecurityUtils.currentUserId().orElseThrow());
        boolean following = shopService.toggleFollow(user, id);
        return Map.of("success", true, "following", following,
                "followerCount", shopService.getById(id).getFollowerCount(),
                "message", following ? "Đã theo dõi shop" : "Đã bỏ theo dõi shop");
    }
}
