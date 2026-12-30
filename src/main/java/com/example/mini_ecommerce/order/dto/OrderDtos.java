package com.example.mini_ecommerce.order.dto;

import com.example.mini_ecommerce.order.entity.Order;
import com.example.mini_ecommerce.order.entity.OrderItem;
import com.example.mini_ecommerce.order.entity.OrderStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class OrderDtos {

    private OrderDtos() {
    }

    public record CheckoutRequest(
            @NotBlank(message = "Tên người nhận không được để trống")
            @Size(max = 150, message = "Tên người nhận tối đa 150 ký tự")
            String shippingName,

            @NotBlank(message = "Số điện thoại không được để trống")
            @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
            String shippingPhone,

            @NotBlank(message = "Địa chỉ giao hàng không được để trống")
            @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự")
            String shippingAddress,

            @Size(max = 50, message = "Mã voucher tối đa 50 ký tự")
            String voucherCode
    ) {
    }

    public record UpdateOrderStatusRequest(
            @NotNull(message = "Trạng thái không được để trống")
            OrderStatus status
    ) {
    }

    public record OrderItemResponse(
            Long id,
            Long variantId,
            String productName,
            String sku,
            Long unitPrice,
            Integer quantity,
            Long lineTotal
    ) {
        public static OrderItemResponse from(OrderItem item) {
            return new OrderItemResponse(
                    item.getId(),
                    item.getVariantId(),
                    item.getProductName(),
                    item.getSku(),
                    item.getUnitPrice(),
                    item.getQuantity(),
                    item.getUnitPrice() * item.getQuantity()
            );
        }
    }

    public record OrderSummaryResponse(
            Long id,
            String orderCode,
            Long userId,
            OrderStatus status,
            Long subtotal,
            Long discountAmount,
            Long totalAmount,
            Instant reservedUntil,
            Instant createdAt
    ) {
        public static OrderSummaryResponse from(Order order) {
            return new OrderSummaryResponse(
                    order.getId(),
                    order.getOrderCode(),
                    order.getUserId(),
                    order.getStatus(),
                    order.getSubtotal(),
                    order.getDiscountAmount(),
                    order.getTotalAmount(),
                    order.getReservedUntil(),
                    order.getCreatedAt()
            );
        }
    }

    public record OrderDetailResponse(
            Long id,
            String orderCode,
            Long userId,
            OrderStatus status,
            Long subtotal,
            Long discountAmount,
            Long totalAmount,
            Long voucherId,
            String shippingName,
            String shippingPhone,
            String shippingAddress,
            Instant reservedUntil,
            Instant createdAt,
            Instant updatedAt,
            List<OrderItemResponse> items
    ) {
        public static OrderDetailResponse from(Order order, List<OrderItem> items) {
            return new OrderDetailResponse(
                    order.getId(),
                    order.getOrderCode(),
                    order.getUserId(),
                    order.getStatus(),
                    order.getSubtotal(),
                    order.getDiscountAmount(),
                    order.getTotalAmount(),
                    order.getVoucherId(),
                    order.getShippingName(),
                    order.getShippingPhone(),
                    order.getShippingAddress(),
                    order.getReservedUntil(),
                    order.getCreatedAt(),
                    order.getUpdatedAt(),
                    items.stream().map(OrderItemResponse::from).toList()
            );
        }
    }
}
