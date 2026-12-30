package com.example.mini_ecommerce.catalog.controller;

import com.example.mini_ecommerce.catalog.dto.ProductDtos.ProductDetailResponse;
import com.example.mini_ecommerce.catalog.dto.ProductDtos.ProductSummaryResponse;
import com.example.mini_ecommerce.catalog.service.ProductService;
import com.example.mini_ecommerce.common.web.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public PageResponse<ProductSummaryResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long minPrice,
            @RequestParam(required = false) Long maxPrice,
            @RequestParam(required = false) Boolean inStock,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return productService.listProducts(q, categoryId, minPrice, maxPrice, inStock, pageable);
    }

    @GetMapping("/{id}")
    public ProductDetailResponse getById(@PathVariable Long id) {
        return productService.getPublicProduct(id);
    }
}
