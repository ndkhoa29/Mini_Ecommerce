package com.example.mini_ecommerce.notification.event;

public record OrderEvent(
        EventType type,
        Long orderId,
        String orderCode,
        Long userId,
        Long totalAmount
) {
    public enum EventType {
        ORDER_CREATED,
        ORDER_PAID,
        ORDER_CANCELLED,
        ORDER_EXPIRED,
        ORDER_SHIPPED
    }
}
