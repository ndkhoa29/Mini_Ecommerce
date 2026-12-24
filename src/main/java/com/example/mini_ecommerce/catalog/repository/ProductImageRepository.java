package com.example.mini_ecommerce.catalog.repository;

import com.example.mini_ecommerce.catalog.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    List<ProductImage> findAllByProductIdOrderBySortOrderAsc(Long productId);

    List<ProductImage> findAllByProductIdInAndPrimaryTrue(Collection<Long> productIds);

    long countByProductId(Long productId);
}
