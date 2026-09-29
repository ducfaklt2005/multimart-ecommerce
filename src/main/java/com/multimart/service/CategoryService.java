package com.multimart.service;

import com.multimart.dto.CategoryForm;
import com.multimart.exception.BusinessException;
import com.multimart.exception.NotFoundException;
import com.multimart.model.Category;
import com.multimart.repository.CategoryRepository;
import com.multimart.repository.ProductRepository;
import com.multimart.util.SlugUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    /** Cache menu danh mục (đã nạp sẵn children) – làm mới khi admin thay đổi danh mục. */
    private volatile List<Category> menuCache;

    /** Danh mục gốc đang hoạt động kèm danh mục con, dùng cho menu/trang chủ. */
    @Transactional(readOnly = true)
    public List<Category> menu() {
        List<Category> cached = menuCache;
        if (cached != null) return cached;
        List<Category> roots = categoryRepository.findByParentIsNullAndActiveTrueOrderBySortOrderAscNameAsc();
        for (Category root : roots) {
            root.getChildren().size(); // khởi tạo collection để dùng được sau khi detach
        }
        menuCache = roots;
        return roots;
    }

    public void evictCache() {
        menuCache = null;
    }

    /** Toàn bộ danh mục gốc (kể cả ẩn) kèm con – dùng trong trang admin. */
    @Transactional(readOnly = true)
    public List<Category> tree() {
        List<Category> roots = categoryRepository.findByParentIsNullOrderBySortOrderAscNameAsc();
        roots.forEach(r -> r.getChildren().size());
        return roots;
    }

    /** Danh sách phẳng để hiển thị select: gốc rồi đến các con. */
    @Transactional(readOnly = true)
    public List<Category> flatList() {
        List<Category> result = new ArrayList<>();
        for (Category root : tree()) {
            result.add(root);
            result.addAll(root.getChildren());
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<Category> roots() {
        return categoryRepository.findByParentIsNullOrderBySortOrderAscNameAsc();
    }

    @Transactional(readOnly = true)
    public Category getBySlug(String slug) {
        return categoryRepository.findBySlug(slug).orElseThrow(() -> new NotFoundException("Không tìm thấy danh mục"));
    }

    @Transactional(readOnly = true)
    public Category getById(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new NotFoundException("Không tìm thấy danh mục"));
    }

    /** Id của danh mục và toàn bộ danh mục con (để lọc sản phẩm). */
    @Transactional(readOnly = true)
    public List<Long> idsIncludingChildren(Category category) {
        List<Long> ids = new ArrayList<>();
        ids.add(category.getId());
        categoryRepository.findByParentOrderBySortOrderAscNameAsc(category).forEach(c -> ids.add(c.getId()));
        return ids;
    }

    public CategoryForm toForm(Category c) {
        CategoryForm f = new CategoryForm();
        f.setId(c.getId());
        f.setName(c.getName());
        f.setParentId(c.getParent() == null ? null : c.getParent().getId());
        f.setIcon(c.getIcon());
        f.setSortOrder(c.getSortOrder());
        f.setActive(c.isActive());
        return f;
    }

    @Transactional
    public Category save(CategoryForm form) {
        Category c = form.getId() == null ? new Category() : getById(form.getId());
        Category parent = null;
        if (form.getParentId() != null) {
            parent = getById(form.getParentId());
            if (parent.getParent() != null) throw new BusinessException("Chỉ hỗ trợ danh mục 2 cấp");
            if (c.getId() != null && parent.getId().equals(c.getId())) throw new BusinessException("Danh mục cha không hợp lệ");
            if (c.getId() != null && categoryRepository.countByParent(c) > 0) {
                throw new BusinessException("Danh mục đang có danh mục con nên không thể chuyển thành danh mục con");
            }
        }
        c.setName(form.getName().trim());
        if (c.getSlug() == null) {
            c.setSlug(SlugUtil.uniqueSlug(form.getName(), categoryRepository::existsBySlug));
        }
        c.setParent(parent);
        c.setIcon(form.getIcon() == null || form.getIcon().isBlank() ? null : form.getIcon().trim());
        c.setSortOrder(form.getSortOrder());
        c.setActive(form.isActive());
        Category saved = categoryRepository.save(c);
        evictCache();
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Category c = getById(id);
        if (categoryRepository.countByParent(c) > 0) throw new BusinessException("Hãy xóa các danh mục con trước");
        if (productRepository.countByCategory(c) > 0) throw new BusinessException("Danh mục đang có sản phẩm, không thể xóa");
        categoryRepository.delete(c);
        evictCache();
    }

    @Transactional(readOnly = true)
    public long count() {
        return categoryRepository.count();
    }
}
