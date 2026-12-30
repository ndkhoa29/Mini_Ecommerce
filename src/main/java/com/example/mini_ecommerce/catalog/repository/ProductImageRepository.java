package com.example.mini_ecommerce.catalog.repository;

import com.example.mini_ecommerce.catalog.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    List<ProductImage> findAllByProductIdOrderBySortOrderAsc(Long productId);

    List<ProductImage> findAllByProductIdInAndPrimaryTrue(Collection<Long> productIds);

    Optional<ProductImage> findByIdAndProductId(Long id, Long productId);

    Optional<ProductImage> findFirstByProductIdAndPrimaryTrue(Long productId);

    long countByProductId(Long productId);
}
