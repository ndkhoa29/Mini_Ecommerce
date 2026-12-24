package com.example.mini_ecommerce.catalog.repository;

import com.example.mini_ecommerce.catalog.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    @EntityGraph(attributePaths = "category")
    Optional<Product> findWithCategoryByIdAndActiveTrue(Long id);

    @EntityGraph(attributePaths = "category")
    Optional<Product> findWithCategoryById(Long id);

    @Query("""
            SELECT p FROM Product p
            WHERE p.active = true
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
              AND (
                    :minPrice IS NULL AND :maxPrice IS NULL AND :inStock IS NULL
                    OR EXISTS (
                        SELECT 1 FROM ProductVariant v
                        WHERE v.product = p
                          AND v.active = true
                          AND (:minPrice IS NULL OR v.price >= :minPrice)
                          AND (:maxPrice IS NULL OR v.price <= :maxPrice)
                          AND (:inStock IS NULL OR :inStock = false OR (v.stockOnHand - v.stockReserved) > 0)
                    )
              )
            """)
    Page<Product> findActiveWithFilters(
            @Param("categoryId") Long categoryId,
            @Param("minPrice") Long minPrice,
            @Param("maxPrice") Long maxPrice,
            @Param("inStock") Boolean inStock,
            Pageable pageable
    );
}
