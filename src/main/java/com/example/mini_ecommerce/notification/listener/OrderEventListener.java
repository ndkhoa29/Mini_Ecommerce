package com.example.mini_ecommerce.notification.listener;

import com.example.mini_ecommerce.notification.event.OrderEvent;
import com.example.mini_ecommerce.notification.service.EmailNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

// Chỉ gửi email sau khi transaction đã commit thành công để tránh gửi nhầm khi rollback
@Component
@RequiredArgsConstructor
public class OrderEventListener {

    private final EmailNotificationService emailNotificationService;

    @Async("emailExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderEvent(OrderEvent event) {
        emailNotificationService.sendOrderEventEmail(event);
    }
}
