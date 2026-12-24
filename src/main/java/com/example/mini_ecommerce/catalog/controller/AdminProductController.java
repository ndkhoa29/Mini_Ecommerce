package com.example.mini_ecommerce.catalog.controller;

import com.example.mini_ecommerce.catalog.dto.ProductDtos.CreateProductRequest;
import com.example.mini_ecommerce.catalog.dto.ProductDtos.CreateVariantRequest;
import com.example.mini_ecommerce.catalog.dto.ProductDtos.ProductDetailResponse;
import com.example.mini_ecommerce.catalog.dto.ProductDtos.ProductVariantResponse;
import com.example.mini_ecommerce.catalog.dto.ProductDtos.UpdateProductRequest;
import com.example.mini_ecommerce.catalog.dto.ProductDtos.UpdateVariantRequest;
import com.example.mini_ecommerce.catalog.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminProductController {

    private final ProductService productService;

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductDetailResponse createProduct(@Valid @RequestBody CreateProductRequest request) {
        return productService.createProduct(request);
    }

    @PutMapping("/products/{id}")
    public ProductDetailResponse updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductRequest request
    ) {
        return productService.updateProduct(id, request);
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivateProduct(@PathVariable Long id) {
        productService.deactivateProduct(id);
    }

    @PostMapping("/products/{id}/variants")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductVariantResponse addVariant(
            @PathVariable Long id,
            @Valid @RequestBody CreateVariantRequest request
    ) {
        return productService.addVariant(id, request);
    }

    @PutMapping("/variants/{id}")
    public ProductVariantResponse updateVariant(
            @PathVariable Long id,
            @Valid @RequestBody UpdateVariantRequest request
    ) {
        return productService.updateVariant(id, request);
    }
}
