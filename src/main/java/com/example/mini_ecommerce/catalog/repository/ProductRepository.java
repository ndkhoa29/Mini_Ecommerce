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

    // Tìm kiếm full-text tiếng Việt không dấu, xếp hạng theo ts_rank
    @Query(
            value = """
                    SELECT p.* FROM products p
                    WHERE p.active = true
                      AND p.search_vector @@ websearch_to_tsquery('simple', immutable_unaccent(:q))
                      AND (:categoryId IS NULL OR p.category_id = :categoryId)
                      AND (
                            :minPrice IS NULL AND :maxPrice IS NULL AND :inStock IS NULL
                            OR EXISTS (
                                SELECT 1 FROM product_variants v
                                WHERE v.product_id = p.id
                                  AND v.active = true
                                  AND (:minPrice IS NULL OR v.price >= :minPrice)
                                  AND (:maxPrice IS NULL OR v.price <= :maxPrice)
                                  AND (:inStock IS NULL OR :inStock = false OR (v.stock_on_hand - v.stock_reserved) > 0)
                            )
                      )
                    ORDER BY ts_rank(p.search_vector, websearch_to_tsquery('simple', immutable_unaccent(:q))) DESC, p.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(*) FROM products p
                    WHERE p.active = true
                      AND p.search_vector @@ websearch_to_tsquery('simple', immutable_unaccent(:q))
                      AND (:categoryId IS NULL OR p.category_id = :categoryId)
                      AND (
                            :minPrice IS NULL AND :maxPrice IS NULL AND :inStock IS NULL
                            OR EXISTS (
                                SELECT 1 FROM product_variants v
                                WHERE v.product_id = p.id
                                  AND v.active = true
                                  AND (:minPrice IS NULL OR v.price >= :minPrice)
                                  AND (:maxPrice IS NULL OR v.price <= :maxPrice)
                                  AND (:inStock IS NULL OR :inStock = false OR (v.stock_on_hand - v.stock_reserved) > 0)
                            )
                      )
                    """,
            nativeQuery = true
    )
    Page<Product> searchFullText(
            @Param("q") String q,
            @Param("categoryId") Long categoryId,
            @Param("minPrice") Long minPrice,
            @Param("maxPrice") Long maxPrice,
            @Param("inStock") Boolean inStock,
            Pageable pageable
    );

    // Fallback tìm gần đúng bằng pg_trgm khi full-text không có kết quả
    @Query(
            value = """
                    SELECT p.* FROM products p
                    WHERE p.active = true
                      AND similarity(immutable_unaccent(p.name), immutable_unaccent(:q)) >= 0.15
                      AND (:categoryId IS NULL OR p.category_id = :categoryId)
                      AND (
                            :minPrice IS NULL AND :maxPrice IS NULL AND :inStock IS NULL
                            OR EXISTS (
                                SELECT 1 FROM product_variants v
                                WHERE v.product_id = p.id
                                  AND v.active = true
                                  AND (:minPrice IS NULL OR v.price >= :minPrice)
                                  AND (:maxPrice IS NULL OR v.price <= :maxPrice)
                                  AND (:inStock IS NULL OR :inStock = false OR (v.stock_on_hand - v.stock_reserved) > 0)
                            )
                      )
                    ORDER BY similarity(immutable_unaccent(p.name), immutable_unaccent(:q)) DESC, p.id DESC
                    """,
            countQuery = """
                    SELECT COUNT(*) FROM products p
                    WHERE p.active = true
                      AND similarity(immutable_unaccent(p.name), immutable_unaccent(:q)) >= 0.15
                      AND (:categoryId IS NULL OR p.category_id = :categoryId)
                      AND (
                            :minPrice IS NULL AND :maxPrice IS NULL AND :inStock IS NULL
                            OR EXISTS (
                                SELECT 1 FROM product_variants v
                                WHERE v.product_id = p.id
                                  AND v.active = true
                                  AND (:minPrice IS NULL OR v.price >= :minPrice)
                                  AND (:maxPrice IS NULL OR v.price <= :maxPrice)
                                  AND (:inStock IS NULL OR :inStock = false OR (v.stock_on_hand - v.stock_reserved) > 0)
                            )
                      )
                    """,
            nativeQuery = true
    )
    Page<Product> searchTrigram(
            @Param("q") String q,
            @Param("categoryId") Long categoryId,
            @Param("minPrice") Long minPrice,
            @Param("maxPrice") Long maxPrice,
            @Param("inStock") Boolean inStock,
            Pageable pageable
    );
}
