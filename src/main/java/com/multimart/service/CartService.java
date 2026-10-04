package com.multimart.service;

import com.multimart.dto.CartView;
import com.multimart.exception.BusinessException;
import com.multimart.exception.NotFoundException;
import com.multimart.model.CartItem;
import com.multimart.model.Product;
import com.multimart.model.Shop;
import com.multimart.model.User;
import com.multimart.repository.CartItemRepository;
import com.multimart.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CartService {

    public static final int MAX_QTY_PER_ITEM = 99;

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    @Transactional(noRollbackFor = BusinessException.class)
    public CartItem add(User user, Long productId, int quantity) {
        if (quantity < 1) quantity = 1;
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm"));
        if (!product.isActive() || !product.getShop().isActive()) {
            throw new BusinessException("Sản phẩm hiện không còn được bán");
        }
        if (product.getShop().getOwner().getId().equals(user.getId())) {
            throw new BusinessException("Bạn không thể mua sản phẩm của chính shop mình");
        }
        if (!product.isInStock()) throw new BusinessException("Sản phẩm đã hết hàng");

        CartItem item = cartItemRepository.findByUserAndProduct(user, product).orElseGet(() -> {
            CartItem c = new CartItem();
            c.setUser(user);
            c.setProduct(product);
            c.setQuantity(0);
            return c;
        });
        int newQty = item.getQuantity() + quantity;
        if (newQty > product.getStock()) {
            throw new BusinessException("Chỉ còn " + product.getStock() + " sản phẩm trong kho"
                    + (item.getQuantity() > 0 ? " (giỏ hàng của bạn đã có " + item.getQuantity() + ")" : ""));
        }
        if (newQty > MAX_QTY_PER_ITEM) throw new BusinessException("Tối đa " + MAX_QTY_PER_ITEM + " sản phẩm mỗi loại");
        item.setQuantity(newQty);
        return cartItemRepository.save(item);
    }

    @Transactional
    public void updateQuantity(User user, Long itemId, int quantity) {
        CartItem item = cartItemRepository.findByIdAndUser(itemId, user)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm trong giỏ"));
        if (quantity <= 0) {
            cartItemRepository.delete(item);
            return;
        }
        Product product = item.getProduct();
        if (quantity > product.getStock()) {
            throw new BusinessException("Chỉ còn " + product.getStock() + " sản phẩm trong kho");
        }
        if (quantity > MAX_QTY_PER_ITEM) throw new BusinessException("Tối đa " + MAX_QTY_PER_ITEM + " sản phẩm mỗi loại");
        item.setQuantity(quantity);
    }

    @Transactional
    public void remove(User user, Long itemId) {
        cartItemRepository.findByIdAndUser(itemId, user).ifPresent(cartItemRepository::delete);
    }

    @Transactional
    public void clear(User user) {
        cartItemRepository.clearCart(user);
    }

    @Transactional(readOnly = true)
    public int count(Long userId) {
        return userId == null ? 0 : cartItemRepository.countItems(userId);
    }

    @Transactional(readOnly = true)
    public List<CartItem> items(User user) {
        return cartItemRepository.findCart(user);
    }

    /** Giỏ hàng gom theo shop kèm kiểm tra tình trạng từng dòng. */
    @Transactional(readOnly = true)
    public CartView view(User user) {
        List<CartItem> items = cartItemRepository.findCart(user);
        Map<Shop, List<CartView.Line>> byShop = new LinkedHashMap<>();
        int totalItems = 0;
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : items) {
            Product p = item.getProduct();
            String issue = null;
            if (!p.isActive() || !p.getShop().isActive()) issue = "Sản phẩm ngừng bán";
            else if (!p.isInStock()) issue = "Hết hàng";
            else if (item.getQuantity() > p.getStock()) issue = "Chỉ còn " + p.getStock() + " sản phẩm";
            boolean available = issue == null;
            byShop.computeIfAbsent(p.getShop(), s -> new ArrayList<>()).add(new CartView.Line(item, available, issue));
            if (available) {
                totalItems += item.getQuantity();
                subtotal = subtotal.add(item.getLineTotal());
            }
        }
        List<CartView.ShopGroup> groups = new ArrayList<>();
        byShop.forEach((shop, lines) -> {
            BigDecimal shopSubtotal = lines.stream().filter(CartView.Line::isAvailable)
                    .map(l -> l.item().getLineTotal()).reduce(BigDecimal.ZERO, BigDecimal::add);
            groups.add(new CartView.ShopGroup(shop, lines, shopSubtotal));
        });
        return new CartView(groups, totalItems, subtotal);
    }
}
