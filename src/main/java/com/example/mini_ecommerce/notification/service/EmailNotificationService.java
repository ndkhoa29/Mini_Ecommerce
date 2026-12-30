package com.example.mini_ecommerce.notification.service;

import com.example.mini_ecommerce.notification.entity.EmailLog;
import com.example.mini_ecommerce.notification.event.OrderEvent;
import com.example.mini_ecommerce.notification.repository.EmailLogRepository;
import com.example.mini_ecommerce.user.entity.User;
import com.example.mini_ecommerce.user.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailNotificationService {

    private final JavaMailSender mailSender;
    private final UserService userService;
    private final EmailLogRepository emailLogRepository;
    private final Clock clock;

    @Value("${app.mail.from:no-reply@shop.local}")
    private String fromAddress;

    public void sendOrderEventEmail(OrderEvent event) {
        String type = event.type().name();
        try {
            User user = userService.getEntityById(event.userId());
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(user.getEmail());
            message.setSubject(buildSubject(event));
            message.setText(buildBody(event, user.getFullName()));
            mailSender.send(message);

            emailLogRepository.save(new EmailLog(
                    event.orderId(), type, "SENT", null, Instant.now(clock)));
            log.info("Sent email {} for order {}", type, event.orderCode());
        } catch (Exception ex) {
            emailLogRepository.save(new EmailLog(
                    event.orderId(), type, "FAILED", ex.getMessage(), Instant.now(clock)));
            log.error("Failed to send email {} for order {}: {}", type, event.orderCode(), ex.getMessage());
        }
    }

    private String buildSubject(OrderEvent event) {
        return switch (event.type()) {
            case ORDER_CREATED -> "Xác nhận đặt hàng " + event.orderCode();
            case ORDER_PAID -> "Thanh toán thành công " + event.orderCode();
            case ORDER_CANCELLED -> "Đơn hàng đã bị hủy " + event.orderCode();
            case ORDER_EXPIRED -> "Đơn hàng hết hạn thanh toán " + event.orderCode();
            case ORDER_SHIPPED -> "Đơn hàng đang được giao " + event.orderCode();
        };
    }

    private String buildBody(OrderEvent event, String fullName) {
        String greeting = "Xin chào " + fullName + ",\n\n";
        String summary = "Mã đơn hàng: " + event.orderCode() + "\n"
                + "Tổng tiền: " + event.totalAmount() + " VND\n\n";
        String detail = switch (event.type()) {
            case ORDER_CREATED -> "Đơn hàng của bạn đã được tạo và đang chờ thanh toán.\n";
            case ORDER_PAID -> "Chúng tôi đã nhận được thanh toán cho đơn hàng của bạn.\n";
            case ORDER_CANCELLED -> "Đơn hàng của bạn đã được hủy.\n";
            case ORDER_EXPIRED -> "Đơn hàng của bạn đã tự động hết hạn do quá thời gian thanh toán.\n";
            case ORDER_SHIPPED -> "Đơn hàng của bạn đã được bàn giao cho đơn vị vận chuyển.\n";
        };
        return greeting + detail + summary + "Cảm ơn bạn đã mua sắm tại Mini Ecommerce!";
    }
}
