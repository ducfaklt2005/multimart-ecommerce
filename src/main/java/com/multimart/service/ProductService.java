package com.multimart.service;

import com.multimart.dto.ProductFilter;
import com.multimart.dto.ProductForm;
import com.multimart.exception.BusinessException;
import com.multimart.exception.NotFoundException;
import com.multimart.model.Category;
import com.multimart.model.Product;
import com.multimart.model.ProductImage;
import com.multimart.model.Shop;
import com.multimart.model.enums.NotificationType;
import com.multimart.model.enums.ProductStatus;
import com.multimart.repository.OrderItemRepository;
import com.multimart.repository.ProductImageRepository;
import com.multimart.repository.ProductRepository;
import com.multimart.repository.spec.ProductSpecs;
import com.multimart.util.SlugUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final ProductImageRepository productImageRepository;
    private final OrderItemRepository orderItemRepository;
    private final CategoryService categoryService;
    private final ShopService shopService;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;

    // ---------- Khách hàng ----------

    @Transactional(readOnly = true)
    public Page<Product> search(ProductFilter filter) {
        List<Long> categoryIds = null;
        if (filter.getCategory() != null && !filter.getCategory().isBlank()) {
            Category category = categoryService.getBySlug(filter.getCategory());
            categoryIds = categoryService.idsIncludingChildren(category);
        }
        Pageable pageable = PageRequest.of(Math.max(0, filter.getPage()), Math.min(Math.max(filter.getSize(), 4), 60));
        return productRepository.findAll(ProductSpecs.publicCatalog(filter, categoryIds), pageable);
    }

    @Transactional(readOnly = true)
    public List<Product> section(String sort, boolean onSale, int limit) {
        ProductFilter f = new ProductFilter();
        f.setSort(sort);
        f.setOnSale(onSale);
        return productRepository.findAll(ProductSpecs.publicCatalog(f, null), PageRequest.of(0, limit)).getContent();
    }

    @Transactional(readOnly = true)
    public List<Product> featured(int limit) {
        List<Product> all = section("best_selling", false, limit * 3);
        List<Product> featured = all.stream().filter(Product::isFeatured).limit(limit).collect(Collectors.toList());
        if (featured.size() < limit) {
            all.stream().filter(p -> !featured.contains(p)).limit(limit - featured.size()).forEach(featured::add);
        }
        return featured;
    }

    /** Sản phẩm công khai theo slug (đang bán, shop đang hoạt động). */
    @Transactional(readOnly = true)
    public Product getPublicBySlug(String slug) {
        Product p = productRepository.findBySlug(slug).orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm"));
        if (!p.isActive() || !p.getShop().isActive()) throw new NotFoundException("Sản phẩm không còn được bán");
        return p;
    }

    @Transactional(readOnly = true)
    public Product getById(Long id) {
        return productRepository.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm"));
    }

    @Transactional
    public void recordView(Long id) {
        productRepository.incrementViewCount(id);
    }

    @Transactional(readOnly = true)
    public List<Product> related(Product product, int limit) {
        return productRepository.findRelated(product.getCategory(), product.getId(), PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public List<Product> suggest(String keyword, int limit) {
        if (keyword == null || keyword.isBlank()) return List.of();
        return productRepository.suggest(keyword.trim(), PageRequest.of(0, limit));
    }

    /** Lấy sản phẩm theo danh sách id, giữ nguyên thứ tự truyền vào (dùng cho "đã xem gần đây"). */
    @Transactional(readOnly = true)
    public List<Product> findActiveByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        Map<Long, Product> byId = productRepository.findActiveByIds(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        List<Product> result = new ArrayList<>();
        for (Long id : ids) {
            Product p = byId.get(id);
            if (p != null) result.add(p);
        }
        return result;
    }

    // ---------- Người bán ----------

    @Transactional(readOnly = true)
    public Page<Product> pageForShop(Shop shop, String keyword, ProductStatus status, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return productRepository.sellerSearch(shop, kw, status, pageable);
    }

    @Transactional(readOnly = true)
    public Product getForShop(Long id, Shop shop) {
        return productRepository.findByIdAndShop(id, shop).orElseThrow(() -> new NotFoundException("Không tìm thấy sản phẩm"));
    }

    @Transactional(readOnly = true)
    public List<Product> lowStock(Shop shop, int threshold, int limit) {
        return productRepository.findByShopAndStatusAndStockLessThanEqualOrderByStockAsc(
                shop, ProductStatus.ACTIVE, threshold, PageRequest.of(0, limit));
    }

    @Transactional(readOnly = true)
    public long countForShop(Shop shop) {
        return productRepository.countByShop(shop);
    }

    public ProductForm toForm(Product p) {
        ProductForm f = new ProductForm();
        f.setId(p.getId());
        f.setName(p.getName());
        f.setCategoryId(p.getCategory().getId());
        f.setBrand(p.getBrand());
        f.setSku(p.getSku());
        f.setShortDescription(p.getShortDescription());
        f.setDescription(p.getDescription());
        f.setPrice(p.getPrice());
        f.setSalePrice(p.getSalePrice());
        f.setStock(p.getStock());
        f.setStatus(p.getStatus());
        f.setFeatured(p.isFeatured());
        return f;
    }

    @Transactional
    public Product create(Shop shop, ProductForm form) {
        if (form.getSalePrice() != null && form.getSalePrice().signum() > 0 && form.getPrice() != null
                && form.getSalePrice().compareTo(form.getPrice()) >= 0) {
            throw new BusinessException("Giá khuyến mãi phải nhỏ hơn giá gốc");
        }
        Product p = new Product();
        p.setShop(shop);
        p.setSlug(SlugUtil.uniqueSlug(form.getName(), productRepository::existsBySlug));
        apply(p, form);
        Product saved = productRepository.save(p);
        shopService.refreshProductCount(shop);
        if (saved.isActive()) {
            for (var follower : shopService.followers(shop)) {
                notificationService.notify(follower, NotificationType.PROMO,
                        shop.getName() + " vừa đăng sản phẩm mới",
                        "Sản phẩm \"" + saved.getName() + "\" vừa được mở bán!",
                        "/products/" + saved.getSlug());
            }
        }
        return saved;
    }

    @Transactional
    public Product update(Shop shop, ProductForm form) {
        Product p = getForShop(form.getId(), shop);
        if (p.getStatus() == ProductStatus.BANNED && form.getStatus() != ProductStatus.BANNED) {
            throw new BusinessException("Sản phẩm đang bị sàn khóa, không thể đổi trạng thái");
        }
        if (form.getSalePrice() != null && form.getSalePrice().signum() > 0 && form.getPrice() != null
                && form.getSalePrice().compareTo(form.getPrice()) >= 0) {
            throw new BusinessException("Giá khuyến mãi phải nhỏ hơn giá gốc");
        }
        apply(p, form);
        Product saved = productRepository.save(p);
        shopService.refreshProductCount(shop);
        return saved;
    }

    private void apply(Product p, ProductForm form) {
        p.setName(form.getName().trim());
        p.setCategory(categoryService.getById(form.getCategoryId()));
        p.setBrand(trimToNull(form.getBrand()));
        p.setSku(trimToNull(form.getSku()));
        p.setShortDescription(trimToNull(form.getShortDescription()));
        p.setDescription(trimToNull(form.getDescription()));
        p.setPrice(form.getPrice().setScale(0, java.math.RoundingMode.HALF_UP));
        BigDecimal sale = form.getSalePrice();
        if (sale != null && sale.signum() > 0 && sale.compareTo(p.getPrice()) < 0) {
            p.setSalePrice(sale.setScale(0, java.math.RoundingMode.HALF_UP));
        } else {
            p.setSalePrice(null);
        }
        p.setStock(form.getStock());
        if (p.getStatus() != ProductStatus.BANNED) {
            p.setStatus(form.getStatus() == null ? ProductStatus.ACTIVE : form.getStatus());
        }
        p.setFeatured(form.isFeatured());

        if (form.getImages() != null) {
            int order = p.getImages().size();
            for (MultipartFile file : form.getImages()) {
                if (FileStorageService.isEmpty(file)) continue;
                String url = fileStorageService.store(file, "products");
                p.addImage(new ProductImage(url, order++));
            }
        }
        if (p.getThumbnail() == null && !p.getImages().isEmpty()) {
            p.setThumbnail(p.getImages().get(0).getUrl());
        }
    }

    @Transactional
    public void deleteImage(Shop shop, Long productId, Long imageId) {
        Product p = getForShop(productId, shop);
        ProductImage img = productImageRepository.findByIdAndProduct(imageId, p)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy ảnh"));
        p.removeImage(img);
        fileStorageService.delete(img.getUrl());
        if (img.getUrl().equals(p.getThumbnail())) {
            p.setThumbnail(p.getImages().isEmpty() ? null : p.getImages().get(0).getUrl());
        }
    }

    @Transactional
    public void setThumbnail(Shop shop, Long productId, Long imageId) {
        Product p = getForShop(productId, shop);
        ProductImage img = productImageRepository.findByIdAndProduct(imageId, p)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy ảnh"));
        p.setThumbnail(img.getUrl());
    }

    @Transactional
    public void toggleStatus(Shop shop, Long productId) {
        Product p = getForShop(productId, shop);
        if (p.getStatus() == ProductStatus.BANNED) throw new BusinessException("Sản phẩm đang bị sàn khóa");
        p.setStatus(p.getStatus() == ProductStatus.ACTIVE ? ProductStatus.HIDDEN : ProductStatus.ACTIVE);
        shopService.refreshProductCount(shop);
    }

    @Transactional
    public void delete(Shop shop, Long productId) {
        Product p = getForShop(productId, shop);
        if (orderItemRepository.existsByProduct(p)) {
            throw new BusinessException("Sản phẩm đã có đơn hàng nên không thể xóa. Hãy chuyển sang trạng thái ẩn.");
        }
        List<String> urls = p.getImages().stream().map(ProductImage::getUrl).toList();
        productRepository.delete(p);
        urls.forEach(fileStorageService::delete);
        shopService.refreshProductCount(shop);
    }

    @Transactional
    public void updateStock(Shop shop, Long productId, int stock) {
        if (stock < 0) throw new BusinessException("Tồn kho không được âm");
        Product p = getForShop(productId, shop);
        p.setStock(stock);
    }

    // ---------- Admin ----------

    @Transactional(readOnly = true)
    public Page<Product> adminSearch(String keyword, ProductStatus status, Pageable pageable) {
        String kw = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return productRepository.adminSearch(kw, status, pageable);
    }

    @Transactional
    public void ban(Long productId, String reason) {
        Product p = getById(productId);
        p.setStatus(ProductStatus.BANNED);
        p.setBanReason(trimToNull(reason));
        shopService.refreshProductCount(p.getShop());
        notificationService.notify(p.getShop().getOwner(), NotificationType.SHOP, "Sản phẩm bị khóa",
                "Sản phẩm \"" + p.getName() + "\" đã bị sàn khóa" + (reason == null || reason.isBlank() ? "." : ": " + reason),
                "/seller/products/" + p.getId() + "/edit");
    }

    @Transactional
    public void unban(Long productId) {
        Product p = getById(productId);
        if (p.getStatus() != ProductStatus.BANNED) throw new BusinessException("Sản phẩm không bị khóa");
        p.setStatus(ProductStatus.HIDDEN);
        p.setBanReason(null);
        notificationService.notify(p.getShop().getOwner(), NotificationType.SHOP, "Sản phẩm được mở khóa",
                "Sản phẩm \"" + p.getName() + "\" đã được mở khóa, bạn có thể bật bán lại.",
                "/seller/products/" + p.getId() + "/edit");
    }

    @Transactional(readOnly = true)
    public long countAll() {
        return productRepository.count();
    }

    @Transactional(readOnly = true)
    public long countByStatus(ProductStatus status) {
        return productRepository.countByStatus(status);
    }

    /** Sắp xếp giảm dần theo % giảm giá (dùng cho khối Flash sale). */
    public List<Product> sortByDiscount(List<Product> products) {
        return products.stream().sorted(Comparator.comparingInt(Product::getDiscountPercent).reversed()).toList();
    }

    private static String trimToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
