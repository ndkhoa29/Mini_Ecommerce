package com.example.mini_ecommerce.catalog.repository;

import com.example.mini_ecommerce.catalog.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    List<ProductVariant> findAllByProductIdOrderByIdAsc(Long productId);

    List<ProductVariant> findAllByProductIdAndActiveTrueOrderByIdAsc(Long productId);

    List<ProductVariant> findAllByProductIdInAndActiveTrue(Collection<Long> productIds);
}
