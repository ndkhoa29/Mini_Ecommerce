package com.example.mini_ecommerce.cart.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.Map;

public final class CartDtos {

    private CartDtos() {
    }

    public record AddCartItemRequest(
            @NotNull(message = "variantId không được để trống")
            Long variantId,

            @NotNull(message = "Số lượng không được để trống")
            @Min(value = 1, message = "Số lượng phải lớn hơn 0")
            Integer quantity
    ) {
    }

    public record UpdateCartItemRequest(
            @NotNull(message = "Số lượng không được để trống")
            @Min(value = 1, message = "Số lượng phải lớn hơn 0")
            Integer quantity
    ) {
    }

    public record CartItemResponse(
            Long id,
            Long variantId,
            Long productId,
            Long categoryId,
            String productName,
            String sku,
            Map<String, Object> attributes,
            Long unitPrice,
            Integer quantity,
            Long lineTotal,
            Integer availableStock,
            boolean active
    ) {
    }

    public record CartResponse(
            Long id,
            List<CartItemResponse> items,
            Long subtotal
    ) {
    }
}
