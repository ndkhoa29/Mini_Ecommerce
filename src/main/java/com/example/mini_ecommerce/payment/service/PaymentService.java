package com.example.mini_ecommerce.payment.service;

import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import com.example.mini_ecommerce.order.entity.Order;
import com.example.mini_ecommerce.order.entity.OrderStatus;
import com.example.mini_ecommerce.order.service.OrderService;
import com.example.mini_ecommerce.payment.dto.PaymentDtos.CallbackResponse;
import com.example.mini_ecommerce.payment.dto.PaymentDtos.InitiatePaymentResponse;
import com.example.mini_ecommerce.payment.dto.PaymentDtos.PaymentResponse;
import com.example.mini_ecommerce.payment.entity.Payment;
import com.example.mini_ecommerce.payment.entity.PaymentCallbackLog;
import com.example.mini_ecommerce.payment.entity.PaymentStatus;
import com.example.mini_ecommerce.payment.gateway.PaymentGateway;
import com.example.mini_ecommerce.payment.gateway.PaymentGateway.CallbackResult;
import com.example.mini_ecommerce.payment.gateway.PaymentGateway.PaymentUrl;
import com.example.mini_ecommerce.payment.repository.PaymentCallbackLogRepository;
import com.example.mini_ecommerce.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final Duration MIN_REMAINING_FOR_NEW_LINK = Duration.ofMinutes(2);
    private static final Duration LINK_EXPIRY_BUFFER = Duration.ofMinutes(1);

    private final PaymentRepository paymentRepository;
    private final PaymentCallbackLogRepository callbackLogRepository;
    private final OrderService orderService;
    private final PaymentGateway paymentGateway;
    private final Clock clock;

    @Transactional
    public InitiatePaymentResponse initiatePayment(Long userId, Long orderId) {
        Order order = orderService.getOrderEntityForUser(userId, orderId);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessException(ErrorCode.ORD_003,
                    "Đơn hàng không ở trạng thái chờ thanh toán (hiện tại: " + order.getStatus() + ")");
        }

        Instant now = Instant.now(clock);
        if (order.getReservedUntil() == null
                || Duration.between(now, order.getReservedUntil()).compareTo(MIN_REMAINING_FOR_NEW_LINK) < 0) {
            throw new BusinessException(ErrorCode.PAY_004,
                    "Đơn hàng sắp hết hạn giữ hàng, không thể tạo link thanh toán mới");
        }

        // Hủy payment INITIATED cũ (nếu có) để đảm bảo mỗi đơn chỉ có 1 payment đang chờ
        paymentRepository.findFirstByOrderIdAndStatus(order.getId(), PaymentStatus.INITIATED)
                .ifPresent(existing -> {
                    existing.setStatus(PaymentStatus.FAILED);
                    existing.setNote("superseded");
                    existing.setUpdatedAt(now);
                    paymentRepository.saveAndFlush(existing);
                });

        long attempt = paymentRepository.countByOrderId(order.getId()) + 1;
        String txnRef = order.getOrderCode() + "-" + attempt;
        Payment payment = paymentRepository.save(new Payment(
                order.getId(),
                paymentGateway.providerName(),
                txnRef,
                order.getTotalAmount(),
                now
        ));

        Instant linkExpiresAt = order.getReservedUntil().minus(LINK_EXPIRY_BUFFER);
        PaymentUrl paymentUrl = paymentGateway.createPayment(order, payment, linkExpiresAt);
        return new InitiatePaymentResponse(
                payment.getId(),
                payment.getTxnRef(),
                payment.getProvider(),
                payment.getAmount(),
                paymentUrl.url(),
                paymentUrl.expiresAt()
        );
    }

    @Transactional
    public CallbackResponse handleCallback(Map<String, String> params) {
        Instant now = Instant.now(clock);
        CallbackResult result = paymentGateway.verifyCallback(params);

        // Luôn ghi log mọi callback để truy vết, kể cả chữ ký sai
        callbackLogRepository.save(new PaymentCallbackLog(
                result.txnRef() != null ? result.txnRef() : "",
                params.toString(),
                result.signatureValid(),
                now
        ));

        if (!result.signatureValid()) {
            throw new BusinessException(ErrorCode.PAY_001, "Chữ ký thanh toán không hợp lệ");
        }

        Payment payment = paymentRepository.findByTxnRef(result.txnRef())
                .orElseThrow(() -> new BusinessException(ErrorCode.PAY_003,
                        "Không tìm thấy giao dịch: " + result.txnRef()));

        // Xử lý idempotent: nếu callback thành công/hoàn tiền đã được xử lý thì không cập nhật lại
        if (payment.getStatus() == PaymentStatus.SUCCESS
                || payment.getStatus() == PaymentStatus.NEEDS_REFUND) {
            return new CallbackResponse(payment.getTxnRef(), payment.getStatus(), true, "Đã xử lý trước đó");
        }

        if (payment.getAmount() != result.amount()) {
            throw new BusinessException(ErrorCode.PAY_002, "Số tiền thanh toán không khớp");
        }

        payment.setProviderTxnNo(result.providerTxnNo());
        payment.setRawPayload(new HashMap<>(params));
        payment.setUpdatedAt(now);

        if (!result.success()) {
            payment.setStatus(PaymentStatus.FAILED);
            payment.setNote("Thanh toán thất bại hoặc bị hủy");
            return new CallbackResponse(payment.getTxnRef(), payment.getStatus(), false, "Thanh toán thất bại");
        }

        Order order = orderService.getOrderEntityById(payment.getOrderId());
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT) {
            orderService.markOrderPaid(order.getId());
            payment.setStatus(PaymentStatus.SUCCESS);
            return new CallbackResponse(payment.getTxnRef(), payment.getStatus(), false, "Thanh toán thành công");
        }

        // Callback thành công đến muộn sau khi đơn đã EXPIRED
        if (order.getStatus() == OrderStatus.EXPIRED) {
            boolean restored = orderService.tryRestoreExpiredOrderToPaid(order.getId());
            if (restored) {
                payment.setStatus(PaymentStatus.SUCCESS);
                payment.setNote("Khôi phục đơn sau callback đến muộn");
                return new CallbackResponse(payment.getTxnRef(), payment.getStatus(), false, "Đã khôi phục đơn PAID");
            }
            payment.setStatus(PaymentStatus.NEEDS_REFUND);
            payment.setNote("Hết hàng khi callback thành công đến muộn sau EXPIRED");
            return new CallbackResponse(payment.getTxnRef(), payment.getStatus(), false, "Cần hoàn tiền thủ công");
        }

        payment.setStatus(PaymentStatus.NEEDS_REFUND);
        payment.setNote("Đơn ở trạng thái " + order.getStatus() + " khi callback thành công về");
        return new CallbackResponse(payment.getTxnRef(), payment.getStatus(), false, "Cần hoàn tiền thủ công");
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listOrderPayments(Long userId, Long orderId) {
        orderService.getOrderEntityForUser(userId, orderId);
        return paymentRepository.findAllByOrderIdOrderByCreatedAtDescIdDesc(orderId).stream()
                .map(PaymentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listByStatusAdmin(PaymentStatus status) {
        List<Payment> payments = (status != null)
                ? paymentRepository.findAllByStatusOrderByUpdatedAtDesc(status)
                : paymentRepository.findAll();
        return payments.stream().map(PaymentResponse::from).toList();
    }

    @Transactional
    public PaymentResponse markRefundedAdmin(Long paymentId, String note) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PAY_003, "Không tìm thấy payment id=" + paymentId));
        if (payment.getStatus() != PaymentStatus.NEEDS_REFUND) {
            throw new BusinessException(ErrorCode.REQ_001,
                    "Chỉ đánh dấu hoàn tiền cho payment NEEDS_REFUND (hiện tại: " + payment.getStatus() + ")");
        }
        payment.setStatus(PaymentStatus.FAILED);
        payment.setNote(note != null && !note.isBlank() ? "REFUNDED: " + note.trim() : "REFUNDED");
        payment.setUpdatedAt(Instant.now(clock));
        log.info("Admin marked payment refunded (txnRef={})", payment.getTxnRef());
        return PaymentResponse.from(payment);
    }
}
