package com.example.mini_ecommerce.inventory.dto;

import com.example.mini_ecommerce.catalog.entity.ProductVariant;
import com.example.mini_ecommerce.inventory.entity.StockMovement;
import com.example.mini_ecommerce.inventory.entity.StockMovementType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class InventoryDtos {

    private InventoryDtos() {
    }

    public record StockReceiptRequest(
            @NotNull(message = "Số lượng nhập không được để trống")
            @Min(value = 1, message = "Số lượng nhập phải lớn hơn 0")
            Integer quantity,

            @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
            String note
    ) {
    }

    public record StockMovementResponse(
            Long id,
            Long variantId,
            Long orderId,
            StockMovementType type,
            Integer qtyDelta,
            Integer onHandAfter,
            Integer reservedAfter,
            String note,
            Instant createdAt
    ) {
        public static StockMovementResponse from(StockMovement m) {
            return new StockMovementResponse(
                    m.getId(),
                    m.getVariantId(),
                    m.getOrderId(),
                    m.getType(),
                    m.getQtyDelta(),
                    m.getOnHandAfter(),
                    m.getReservedAfter(),
                    m.getNote(),
                    m.getCreatedAt()
            );
        }
    }

    public record LowStockVariantResponse(
            Long variantId,
            Long productId,
            String productName,
            String sku,
            Integer stockOnHand,
            Integer stockReserved,
            Integer availableStock
    ) {
        public static LowStockVariantResponse from(ProductVariant v) {
            return new LowStockVariantResponse(
                    v.getId(),
                    v.getProduct().getId(),
                    v.getProduct().getName(),
                    v.getSku(),
                    v.getStockOnHand(),
                    v.getStockReserved(),
                    v.getAvailableStock()
            );
        }
    }
}
