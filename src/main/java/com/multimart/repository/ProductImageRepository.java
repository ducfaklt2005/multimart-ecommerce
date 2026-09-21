package com.multimart.repository;

import com.multimart.model.Product;
import com.multimart.model.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    Optional<ProductImage> findByIdAndProduct(Long id, Product product);
}
