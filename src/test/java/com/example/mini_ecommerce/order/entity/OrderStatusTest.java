package com.example.mini_ecommerce.order.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderStatusTest {

    @Test
    void allowsValidTransitionsFromPendingPayment() {
        assertTrue(OrderStatus.PENDING_PAYMENT.canTransitionTo(OrderStatus.PAID));
        assertTrue(OrderStatus.PENDING_PAYMENT.canTransitionTo(OrderStatus.CANCELLED));
        assertTrue(OrderStatus.PENDING_PAYMENT.canTransitionTo(OrderStatus.EXPIRED));
        assertFalse(OrderStatus.PENDING_PAYMENT.canTransitionTo(OrderStatus.SHIPPED));
        assertFalse(OrderStatus.PENDING_PAYMENT.canTransitionTo(OrderStatus.COMPLETED));
    }

    @Test
    void allowsValidTransitionsFromPaidAndShipped() {
        assertTrue(OrderStatus.PAID.canTransitionTo(OrderStatus.SHIPPED));
        assertTrue(OrderStatus.PAID.canTransitionTo(OrderStatus.CANCELLED));
        assertFalse(OrderStatus.PAID.canTransitionTo(OrderStatus.EXPIRED));
        assertFalse(OrderStatus.PAID.canTransitionTo(OrderStatus.COMPLETED));

        assertTrue(OrderStatus.SHIPPED.canTransitionTo(OrderStatus.COMPLETED));
        assertFalse(OrderStatus.SHIPPED.canTransitionTo(OrderStatus.CANCELLED));
    }

    @Test
    void terminalStatesCannotTransitionAnywhere() {
        for (OrderStatus terminal : new OrderStatus[]{OrderStatus.COMPLETED, OrderStatus.CANCELLED, OrderStatus.EXPIRED}) {
            for (OrderStatus target : OrderStatus.values()) {
                assertFalse(terminal.canTransitionTo(target), terminal + " must not transition to " + target);
            }
        }
    }
}
