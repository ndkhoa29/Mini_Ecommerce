package com.example.mini_ecommerce.catalog.controller;

import com.example.mini_ecommerce.catalog.dto.ProductDtos.ProductImageResponse;
import com.example.mini_ecommerce.catalog.service.ProductImageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminProductImageController {

    private final ProductImageService productImageService;

    @PostMapping("/products/{id}/images")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductImageResponse upload(
            @PathVariable Long id,
            @RequestParam(required = false) Long variantId,
            @RequestParam("file") MultipartFile file
    ) {
        return productImageService.upload(id, variantId, file);
    }

    @PatchMapping("/products/{id}/images/{imageId}/primary")
    public ProductImageResponse setPrimary(
            @PathVariable Long id,
            @PathVariable Long imageId
    ) {
        return productImageService.setPrimary(id, imageId);
    }

    @PutMapping("/products/{id}/images/order")
    public List<ProductImageResponse> reorder(
            @PathVariable Long id,
            @Valid @RequestBody ReorderImagesRequest request
    ) {
        return productImageService.reorder(id, request.imageIds());
    }

    @DeleteMapping("/images/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        productImageService.deleteImage(id);
    }

    public record ReorderImagesRequest(@NotEmpty List<Long> imageIds) {
    }
}
