package com.multimart.api;

import com.multimart.service.ProductService;
import com.multimart.service.ShopService;
import com.multimart.util.Fmt;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Gợi ý tìm kiếm nhanh (autocomplete) cho ô tìm kiếm trên header.
 */
@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchApiController {

    private final ProductService productService;
    private final ShopService shopService;
    private final Fmt fmt;

    @GetMapping("/suggest")
    public Map<String, Object> suggest(@RequestParam(name = "q", defaultValue = "") String q) {
        String keyword = q.trim();
        if (keyword.length() < 2) return Map.of("products", List.of(), "shops", List.of());
        List<Map<String, Object>> products = productService.suggest(keyword, 6).stream().map(p -> {
            Map<String, Object> m = new HashMap<>();
            m.put("name", p.getName());
            m.put("slug", p.getSlug());
            m.put("thumbnail", p.getThumbnail());
            m.put("price", fmt.money(p.getEffectivePrice()));
            m.put("shop", p.getShop().getName());
            return m;
        }).toList();
        List<Map<String, Object>> shops = shopService.suggest(keyword, 3).stream().map(s -> {
            Map<String, Object> m = new HashMap<>();
            m.put("name", s.getName());
            m.put("slug", s.getSlug());
            m.put("logo", s.getLogo());
            m.put("initials", s.getInitials());
            m.put("products", s.getProductCount());
            return m;
        }).toList();
        return Map.of("products", products, "shops", shops);
    }
}
