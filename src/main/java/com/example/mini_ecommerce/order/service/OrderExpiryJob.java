package com.example.mini_ecommerce.order.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

// Job định kỳ giải phóng hàng và voucher của các đơn PENDING_PAYMENT quá hạn
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpiryJob {

    private final OrderService orderService;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${shop.expiry-job-delay-ms:60000}")
    public void releaseExpiredOrders() {
        Instant now = Instant.now(clock);
        List<Long> expiredIds = orderService.findExpiredPendingOrderIds(now);
        if (expiredIds.isEmpty()) {
            return;
        }

        log.info("Found {} expired pending orders to release", expiredIds.size());
        for (Long orderId : expiredIds) {
            try {
                orderService.expireOrder(orderId);
            } catch (OptimisticLockingFailureException ex) {
                // Callback thanh toán hoặc khách hủy vừa commit trước -> bỏ qua an toàn
                log.info("Skipping expired order id={} due to concurrent update", orderId);
            } catch (Exception ex) {
                // Cô lập lỗi theo từng đơn để không kéo hỏng cả lô
                log.error("Failed to expire order id={}", orderId, ex);
            }
        }
    }
}
