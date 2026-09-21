package com.multimart.repository;

import com.multimart.model.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Category> findByParentIsNullOrderBySortOrderAscNameAsc();

    List<Category> findByParentIsNullAndActiveTrueOrderBySortOrderAscNameAsc();

    List<Category> findByParentOrderBySortOrderAscNameAsc(Category parent);

    List<Category> findByParentIsNotNullOrderBySortOrderAscNameAsc();

    long countByParent(Category parent);

    List<Category> findAllByOrderBySortOrderAscNameAsc();
}
