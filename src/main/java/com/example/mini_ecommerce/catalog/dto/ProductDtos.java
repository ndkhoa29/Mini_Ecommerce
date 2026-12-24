package com.example.mini_ecommerce.catalog.dto;

import com.example.mini_ecommerce.catalog.entity.Product;
import com.example.mini_ecommerce.catalog.entity.ProductImage;
import com.example.mini_ecommerce.catalog.entity.ProductVariant;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class ProductDtos {

    private ProductDtos() {
    }

    public record CreateProductRequest(
            @NotNull(message = "Danh mục không được để trống")
            Long categoryId,

            @NotBlank(message = "Tên sản phẩm không được để trống")
            @Size(max = 255, message = "Tên sản phẩm tối đa 255 ký tự")
            String name,

            @Size(max = 280, message = "Slug tối đa 280 ký tự")
            String slug,

            String description,

            @NotEmpty(message = "Sản phẩm phải có ít nhất 1 biến thể")
            @Valid
            List<CreateVariantRequest> variants
    ) {
    }

    public record UpdateProductRequest(
            @NotNull(message = "Danh mục không được để trống")
            Long categoryId,

            @NotBlank(message = "Tên sản phẩm không được để trống")
            @Size(max = 255, message = "Tên sản phẩm tối đa 255 ký tự")
            String name,

            @Size(max = 280, message = "Slug tối đa 280 ký tự")
            String slug,

            String description,

            Boolean active
    ) {
    }

    public record CreateVariantRequest(
            @NotBlank(message = "SKU không được để trống")
            @Size(max = 100, message = "SKU tối đa 100 ký tự")
            String sku,

            Map<String, Object> attributes,

            @NotNull(message = "Giá không được để trống")
            @Min(value = 0, message = "Giá phải lớn hơn hoặc bằng 0")
            Long price,

            @Min(value = 0, message = "Tồn kho ban đầu phải lớn hơn hoặc bằng 0")
            Integer initialStock
    ) {
    }

    public record UpdateVariantRequest(
            @NotBlank(message = "SKU không được để trống")
            @Size(max = 100, message = "SKU tối đa 100 ký tự")
            String sku,

            Map<String, Object> attributes,

            @NotNull(message = "Giá không được để trống")
            @Min(value = 0, message = "Giá phải lớn hơn hoặc bằng 0")
            Long price,

            Boolean active
    ) {
    }

    public record ProductVariantResponse(
            Long id,
            String sku,
            Map<String, Object> attributes,
            Long price,
            int availableStock,
            boolean active
    ) {
        public static ProductVariantResponse from(ProductVariant variant) {
            return new ProductVariantResponse(
                    variant.getId(),
                    variant.getSku(),
                    variant.getAttributes(),
                    variant.getPrice(),
                    variant.getAvailableStock(),
                    variant.isActive()
            );
        }
    }

    public record ProductImageResponse(
            Long id,
            Long variantId,
            String url,
            String thumbnailUrl,
            int sortOrder,
            boolean primary
    ) {
        public static ProductImageResponse from(ProductImage image) {
            return new ProductImageResponse(
                    image.getId(),
                    image.getVariant() != null ? image.getVariant().getId() : null,
                    image.getUrl(),
                    image.getThumbnailUrl(),
                    image.getSortOrder(),
                    image.isPrimary()
            );
        }
    }

    public record ProductSummaryResponse(
            Long id,
            String name,
            String slug,
            Long categoryId,
            Long minPrice,
            Long maxPrice,
            boolean inStock,
            String primaryImageUrl,
            String thumbnailUrl
    ) {
    }

    public record ProductDetailResponse(
            Long id,
            String name,
            String slug,
            String description,
            Long categoryId,
            String categoryName,
            boolean active,
            Instant createdAt,
            Instant updatedAt,
            List<ProductVariantResponse> variants,
            List<ProductImageResponse> images
    ) {
        public static ProductDetailResponse from(
                Product product,
                List<ProductVariant> variants,
                List<ProductImage> images
        ) {
            return new ProductDetailResponse(
                    product.getId(),
                    product.getName(),
                    product.getSlug(),
                    product.getDescription(),
                    product.getCategory().getId(),
                    product.getCategory().getName(),
                    product.isActive(),
                    product.getCreatedAt(),
                    product.getUpdatedAt(),
                    variants.stream().map(ProductVariantResponse::from).toList(),
                    images.stream().map(ProductImageResponse::from).toList()
            );
        }
    }
}
