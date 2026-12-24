package com.example.mini_ecommerce.catalog.service;

import com.example.mini_ecommerce.catalog.dto.CategoryDtos.CategoryResponse;
import com.example.mini_ecommerce.catalog.dto.CategoryDtos.CreateCategoryRequest;
import com.example.mini_ecommerce.catalog.dto.CategoryDtos.UpdateCategoryRequest;
import com.example.mini_ecommerce.catalog.entity.Category;
import com.example.mini_ecommerce.catalog.repository.CategoryRepository;
import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import com.example.mini_ecommerce.common.util.SlugUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories() {
        return categoryRepository.findAllByOrderByIdAsc().stream()
                .map(CategoryResponse::from)
                .toList();
    }

    @Transactional
    public CategoryResponse create(CreateCategoryRequest request) {
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);

        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessException(ErrorCode.PRD_004, "Tên danh mục đã tồn tại: " + name);
        }
        if (categoryRepository.existsBySlug(slug)) {
            throw new BusinessException(ErrorCode.PRD_004, "Slug danh mục đã tồn tại: " + slug);
        }

        Category parent = resolveParent(request.parentId());
        Category saved = categoryRepository.save(new Category(name, slug, parent));
        return CategoryResponse.from(saved);
    }

    @Transactional
    public CategoryResponse update(Long id, UpdateCategoryRequest request) {
        Category category = getEntityById(id);
        String name = request.name().trim();
        String slug = resolveSlug(request.slug(), name);

        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessException(ErrorCode.PRD_004, "Tên danh mục đã tồn tại: " + name);
        }
        if (categoryRepository.existsBySlugAndIdNot(slug, id)) {
            throw new BusinessException(ErrorCode.PRD_004, "Slug danh mục đã tồn tại: " + slug);
        }
        if (request.parentId() != null && request.parentId().equals(id)) {
            throw new BusinessException(ErrorCode.REQ_001, "Danh mục không thể là cha của chính nó");
        }

        category.setName(name);
        category.setSlug(slug);
        category.setParent(resolveParent(request.parentId()));
        return CategoryResponse.from(category);
    }

    @Transactional
    public void delete(Long id) {
        Category category = getEntityById(id);
        categoryRepository.delete(category);
    }

    @Transactional(readOnly = true)
    public Category getEntityById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.PRD_003, "Không tìm thấy danh mục id=" + id));
    }

    private Category resolveParent(Long parentId) {
        if (parentId == null) {
            return null;
        }
        return getEntityById(parentId);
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
