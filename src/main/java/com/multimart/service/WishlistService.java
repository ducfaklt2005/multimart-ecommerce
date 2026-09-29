package com.multimart.service;

import com.multimart.exception.NotFoundException;
import com.multimart.model.Product;
import com.multimart.model.User;
import com.multimart.model.WishlistItem;
import com.multimart.repository.ProductRepository;
import com.multimart.repository.WishlistItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class WishlistService {

    private final WishlistItemRepository wishlistItemRepository;
    private final ProductRepository productRepository;

    /** @return true nếu sản phẩm vừa được thêm vào danh sách yêu thích, false nếu vừa bị gỡ. */
    @Transactional
    public boolean toggle(User user, Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm"));
        var existing = wishlistItemRepository.findByUserAndProduct(user, product);
        if (existing.isPresent()) {
            wishlistItemRepository.delete(existing.get());
            return false;
        }
        WishlistItem item = new WishlistItem();
        item.setUser(user);
        item.setProduct(product);
        wishlistItemRepository.save(item);
        return true;
    }

    @Transactional
    public void remove(User user, Long productId) {
        productRepository.findById(productId)
                .flatMap(p -> wishlistItemRepository.findByUserAndProduct(user, p))
                .ifPresent(wishlistItemRepository::delete);
    }

    @Transactional(readOnly = true)
    public Page<WishlistItem> page(User user, Pageable pageable) {
        return wishlistItemRepository.findByUser(user, pageable);
    }

    @Transactional(readOnly = true)
    public Set<Long> productIds(Long userId) {
        return userId == null ? Set.of() : wishlistItemRepository.findProductIdsByUser(userId);
    }

    @Transactional(readOnly = true)
    public long count(User user) {
        return wishlistItemRepository.countByUser(user);
    }
}
