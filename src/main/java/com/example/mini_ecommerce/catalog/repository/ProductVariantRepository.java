package com.example.mini_ecommerce.catalog.repository;

import com.example.mini_ecommerce.catalog.entity.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    List<ProductVariant> findAllByProductIdOrderByIdAsc(Long productId);

    List<ProductVariant> findAllByProductIdAndActiveTrueOrderByIdAsc(Long productId);

    List<ProductVariant> findAllByProductIdInAndActiveTrue(Collection<Long> productIds);

    @Query("""
            SELECT v FROM ProductVariant v
            JOIN FETCH v.product p
            WHERE v.active = true
              AND (v.stockOnHand - v.stockReserved) <= :threshold
            ORDER BY (v.stockOnHand - v.stockReserved) ASC, v.id ASC
            """)
    List<ProductVariant> findLowStockActiveVariants(@Param("threshold") int threshold);

    @Query("""
            SELECT v FROM ProductVariant v
            JOIN FETCH v.product p
            WHERE v.id IN :ids
            """)
    List<ProductVariant> findAllByIdInWithProduct(@Param("ids") Collection<Long> ids);
}
