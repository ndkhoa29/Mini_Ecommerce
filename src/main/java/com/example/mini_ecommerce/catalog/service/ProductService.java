package com.example.mini_ecommerce.catalog.service;

import com.example.mini_ecommerce.catalog.dto.ProductDtos.CreateProductRequest;
import com.example.mini_ecommerce.catalog.dto.ProductDtos.CreateVariantRequest;
import com.example.mini_ecommerce.catalog.dto.ProductDtos.ProductDetailResponse;
import com.example.mini_ecommerce.catalog.dto.ProductDtos.ProductSummaryResponse;
import com.example.mini_ecommerce.catalog.dto.ProductDtos.ProductVariantResponse;
import com.example.mini_ecommerce.catalog.dto.ProductDtos.UpdateProductRequest;
import com.example.mini_ecommerce.catalog.dto.ProductDtos.UpdateVariantRequest;
import com.example.mini_ecommerce.catalog.entity.Category;
import com.example.mini_ecommerce.catalog.entity.Product;
import com.example.mini_ecommerce.catalog.entity.ProductImage;
import com.example.mini_ecommerce.catalog.entity.ProductVariant;
import com.example.mini_ecommerce.catalog.repository.ProductImageRepository;
import com.example.mini_ecommerce.catalog.repository.ProductRepository;
import com.example.mini_ecommerce.catalog.repository.ProductVariantRepository;
import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import com.example.mini_ecommerce.common.util.SlugUtils;
import com.example.mini_ecommerce.common.web.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final ProductImageRepository imageRepository;
    private final CategoryService categoryService;

    @Transactional(readOnly = true)
    public PageResponse<ProductSummaryResponse> listProducts(
            String q,
            Long categoryId,
            Long minPrice,
            Long maxPrice,
            Boolean inStock,
            Pageable pageable
    ) {
        int safeSize = Math.min(Math.max(pageable.getPageSize(), 1), MAX_PAGE_SIZE);
        Page<Product> page;

        if (StringUtils.hasText(q)) {
            String trimmedQuery = q.trim();
            Pageable searchPageable = PageRequest.of(pageable.getPageNumber(), safeSize);
            page = productRepository.searchFullText(
                    trimmedQuery, categoryId, minPrice, maxPrice, inStock, searchPageable);
            if (page.isEmpty()) {
                // Không có kết quả full-text thì fallback sang tìm gần đúng (trigram)
                page = productRepository.searchTrigram(
                        trimmedQuery, categoryId, minPrice, maxPrice, inStock, searchPageable);
            }
        } else {
            Pageable safePageable = PageRequest.of(pageable.getPageNumber(), safeSize, pageable.getSort());
            page = productRepository.findActiveWithFilters(
                    categoryId, minPrice, maxPrice, inStock, safePageable);
        }

        List<Long> productIds = page.getContent().stream().map(Product::getId).toList();
        if (productIds.isEmpty()) {
            return new PageResponse<>(List.of(), page.getNumber(), page.getSize(),
                    page.getTotalElements(), page.getTotalPages());
        }

        // Tải theo lô biến thể và ảnh chính để tránh lỗi N+1 query
        Map<Long, List<ProductVariant>> variantsByProduct = variantRepository
                .findAllByProductIdInAndActiveTrue(productIds).stream()
                .collect(Collectors.groupingBy(v -> v.getProduct().getId()));

        Map<Long, ProductImage> primaryImageByProduct = imageRepository
                .findAllByProductIdInAndPrimaryTrue(productIds).stream()
                .collect(Collectors.toMap(img -> img.getProduct().getId(), Function.identity(), (a, b) -> a));

        List<ProductSummaryResponse> content = page.getContent().stream()
                .map(product -> {
                    List<ProductVariant> variants = variantsByProduct.getOrDefault(product.getId(), List.of());
                    Long min = variants.stream().map(ProductVariant::getPrice).min(Long::compareTo).orElse(null);
                    Long max = variants.stream().map(ProductVariant::getPrice).max(Long::compareTo).orElse(null);
                    boolean available = variants.stream().anyMatch(v -> v.getAvailableStock() > 0);
                    ProductImage primaryImg = primaryImageByProduct.get(product.getId());
                    return new ProductSummaryResponse(
                            product.getId(),
                            product.getName(),
                            product.getSlug(),
                            product.getCategory().getId(),
                            min,
                            max,
                            available,
                            primaryImg != null ? primaryImg.getUrl() : null,
                            primaryImg != null ? primaryImg.getThumbnailUrl() : null
                    );
                })
                .toList();

        return new PageResponse<>(content, page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getPublicProduct(Long id) {
        Product product = productRepository.findWithCategoryByIdAndActiveTrue(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRD_001, "Không tìm thấy sản phẩm id=" + id));
        List<ProductVariant> variants = variantRepository.findAllByProductIdAndActiveTrueOrderByIdAsc(id);
        List<ProductImage> images = imageRepository.findAllByProductIdOrderBySortOrderAsc(id);
        return ProductDetailResponse.from(product, variants, images);
    }

    @Transactional
    public ProductDetailResponse createProduct(CreateProductRequest request) {
        Category category = categoryService.getEntityById(request.categoryId());
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);

        if (productRepository.existsBySlug(slug)) {
            throw new BusinessException(ErrorCode.PRD_004, "Slug sản phẩm đã tồn tại: " + slug);
        }

        Set<String> seenSkus = new HashSet<>();
        for (CreateVariantRequest v : request.variants()) {
            String sku = v.sku().trim();
            if (!seenSkus.add(sku)) {
                throw new BusinessException(ErrorCode.PRD_002, "SKU bị trùng trong request: " + sku);
            }
            if (variantRepository.existsBySku(sku)) {
                throw new BusinessException(ErrorCode.PRD_002, "SKU đã tồn tại: " + sku);
            }
        }

        Product product = productRepository.save(new Product(category, name, slug, request.description()));
        List<ProductVariant> variants = request.variants().stream()
                .map(v -> new ProductVariant(
                        product,
                        v.sku().trim(),
                        v.attributes(),
                        v.price(),
                        v.initialStock()
                ))
                .toList();
        List<ProductVariant> savedVariants = variantRepository.saveAll(variants);
        return ProductDetailResponse.from(product, savedVariants, List.of());
    }

    @Transactional
    public ProductDetailResponse updateProduct(Long id, UpdateProductRequest request) {
        Product product = productRepository.findWithCategoryById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRD_001, "Không tìm thấy sản phẩm id=" + id));
        Category category = categoryService.getEntityById(request.categoryId());
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);

        if (productRepository.existsBySlugAndIdNot(slug, id)) {
            throw new BusinessException(ErrorCode.PRD_004, "Slug sản phẩm đã tồn tại: " + slug);
        }

        product.setCategory(category);
        product.setName(name);
        product.setSlug(slug);
        product.setDescription(request.description());
        if (request.active() != null) {
            product.setActive(request.active());
        }

        List<ProductVariant> variants = variantRepository.findAllByProductIdOrderByIdAsc(id);
        List<ProductImage> images = imageRepository.findAllByProductIdOrderBySortOrderAsc(id);
        return ProductDetailResponse.from(product, variants, images);
    }

    @Transactional
    public void deactivateProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRD_001, "Không tìm thấy sản phẩm id=" + id));
        product.setActive(false);
    }

    @Transactional
    public ProductVariantResponse addVariant(Long productId, CreateVariantRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRD_001, "Không tìm thấy sản phẩm id=" + productId));
        String sku = request.sku().trim();
        if (variantRepository.existsBySku(sku)) {
            throw new BusinessException(ErrorCode.PRD_002, "SKU đã tồn tại: " + sku);
        }
        ProductVariant saved = variantRepository.save(new ProductVariant(
                product, sku, request.attributes(), request.price(), request.initialStock()));
        return ProductVariantResponse.from(saved);
    }

    @Transactional
    public ProductVariantResponse updateVariant(Long variantId, UpdateVariantRequest request) {
        ProductVariant variant = variantRepository.findById(variantId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRD_001, "Không tìm thấy biến thể id=" + variantId));
        String sku = request.sku().trim();
        if (variantRepository.existsBySkuAndIdNot(sku, variantId)) {
            throw new BusinessException(ErrorCode.PRD_002, "SKU đã tồn tại: " + sku);
        }
        variant.setSku(sku);
        if (request.attributes() != null) {
            variant.setAttributes(request.attributes());
        }
        variant.setPrice(request.price());
        if (request.active() != null) {
            variant.setActive(request.active());
        }
        return ProductVariantResponse.from(variant);
    }

    @Transactional(readOnly = true)
    public ProductVariant getVariantEntityById(Long variantId) {
        return variantRepository.findById(variantId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRD_001, "Không tìm thấy biến thể id=" + variantId));
    }

    @Transactional(readOnly = true)
    public List<ProductVariant> getVariantsByIds(Collection<Long> variantIds) {
        if (variantIds == null || variantIds.isEmpty()) {
            return List.of();
        }
        return variantRepository.findAllByIdInWithProduct(variantIds);
    }

    @Transactional(readOnly = true)
    public List<ProductVariant> findLowStockVariants(int threshold) {
        return variantRepository.findLowStockActiveVariants(threshold);
    }

    private String resolveSlug(String requestedSlug, String name) {
        String raw = StringUtils.hasText(requestedSlug) ? requestedSlug : name;
        String slug = SlugUtils.toSlug(raw);
        if (slug.isEmpty()) {
            throw new BusinessException(ErrorCode.REQ_001, "Slug không hợp lệ");
        }
        return slug;
    }
}
