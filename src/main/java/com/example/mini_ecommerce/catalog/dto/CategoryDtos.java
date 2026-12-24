package com.example.mini_ecommerce.catalog.dto;

import com.example.mini_ecommerce.catalog.entity.Category;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class CategoryDtos {

    private CategoryDtos() {
    }

    public record CategoryResponse(
            Long id,
            String name,
            String slug,
            Long parentId
    ) {
        public static CategoryResponse from(Category category) {
            return new CategoryResponse(
                    category.getId(),
                    category.getName(),
                    category.getSlug(),
                    category.getParent() != null ? category.getParent().getId() : null
            );
        }
    }

    public record CreateCategoryRequest(
            @NotBlank(message = "Tên danh mục không được để trống")
            @Size(max = 150, message = "Tên danh mục tối đa 150 ký tự")
            String name,

            @Size(max = 180, message = "Slug tối đa 180 ký tự")
            String slug,

            Long parentId
    ) {
    }

    public record UpdateCategoryRequest(
            @NotBlank(message = "Tên danh mục không được để trống")
            @Size(max = 150, message = "Tên danh mục tối đa 150 ký tự")
            String name,

            @Size(max = 180, message = "Slug tối đa 180 ký tự")
            String slug,

            Long parentId
    ) {
    }
}
