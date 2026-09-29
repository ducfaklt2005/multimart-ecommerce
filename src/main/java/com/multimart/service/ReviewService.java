package com.multimart.service;

import com.multimart.dto.ReviewForm;
import com.multimart.exception.BusinessException;
import com.multimart.exception.NotFoundException;
import com.multimart.model.*;
import com.multimart.model.enums.NotificationType;
import com.multimart.model.enums.OrderStatus;
import com.multimart.repository.OrderRepository;
import com.multimart.repository.ProductRepository;
import com.multimart.repository.ReviewRepository;
import com.multimart.repository.ShopRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ShopRepository shopRepository;
    private final NotificationService notificationService;

    @Transactional
    public Review create(User user, ReviewForm form) {
        Order order = orderRepository.findByCodeAndCustomer(form.getOrderCode(), user)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw new BusinessException("Chỉ có thể đánh giá khi đơn hàng đã hoàn thành");
        }
        OrderItem item = order.getItems().stream()
                .filter(i -> i.getProduct() != null && i.getProduct().getId().equals(form.getProductId()))
                .findFirst()
                .orElseThrow(() -> new BusinessException("Sản phẩm không thuộc đơn hàng này"));
        if (item.isReviewed()) throw new BusinessException("Bạn đã đánh giá sản phẩm này rồi");

        Product product = item.getProduct();
        Review r = new Review();
        r.setUser(user);
        r.setProduct(product);
        r.setOrder(order);
        r.setRating(form.getRating());
        r.setComment(form.getComment() == null || form.getComment().isBlank() ? null : form.getComment().trim());
        r = reviewRepository.save(r);
        item.setReviewed(true);
        recompute(product);

        notificationService.notify(product.getShop().getOwner(), NotificationType.SHOP,
                "Đánh giá mới " + "★".repeat(form.getRating()),
                user.getFullName() + " đã đánh giá \"" + product.getName() + "\"", "/seller/reviews");
        return r;
    }

    @Transactional
    public void recompute(Product product) {
        product.setAvgRating(Math.round(reviewRepository.averageRating(product) * 10) / 10.0);
        product.setReviewCount((int) reviewRepository.countByProduct(product));
        productRepository.save(product);
        Shop shop = product.getShop();
        shop.setRating(Math.round(reviewRepository.shopAverageRating(shop) * 10) / 10.0);
        shop.setReviewCount((int) reviewRepository.countByShop(shop));
        shopRepository.save(shop);
    }

    @Transactional(readOnly = true)
    public Page<Review> pageForProduct(Product product, Integer rating, Pageable pageable) {
        Integer r = rating == null || rating < 1 || rating > 5 ? null : rating;
        return reviewRepository.findByProduct(product, r, pageable);
    }

    /** Mảng 6 phần tử: index 1..5 = số đánh giá theo sao. */
    @Transactional(readOnly = true)
    public long[] distribution(Product product) {
        long[] counts = new long[6];
        for (Object[] row : reviewRepository.ratingDistribution(product)) {
            int star = ((Number) row[0]).intValue();
            if (star >= 1 && star <= 5) counts[star] = ((Number) row[1]).longValue();
        }
        return counts;
    }

    // ---------- Người bán ----------

    @Transactional(readOnly = true)
    public Page<Review> pageForShop(Shop shop, Boolean replied, Pageable pageable) {
        return reviewRepository.findByShop(shop, replied, pageable);
    }

    @Transactional(readOnly = true)
    public List<Review> latestOfShop(Shop shop, int limit) {
        return reviewRepository.findLatestOfShop(shop, PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public long countUnreplied(Shop shop) {
        return reviewRepository.countUnrepliedByShop(shop);
    }

    @Transactional
    public void reply(Shop shop, Long reviewId, String text) {
        if (text == null || text.isBlank()) throw new BusinessException("Vui lòng nhập nội dung phản hồi");
        Review r = reviewRepository.findByIdAndShop(reviewId, shop)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy đánh giá"));
        r.setSellerReply(text.trim());
        r.setRepliedAt(LocalDateTime.now());
        notificationService.notify(r.getUser(), NotificationType.SHOP, "Shop đã phản hồi đánh giá của bạn",
                shop.getName() + " vừa trả lời đánh giá về \"" + r.getProduct().getName() + "\"",
                "/products/" + r.getProduct().getSlug() + "#reviews");
    }
}
