package com.example.mini_ecommerce.payment.dto;

import com.example.mini_ecommerce.payment.entity.Payment;
import com.example.mini_ecommerce.payment.entity.PaymentStatus;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class PaymentDtos {

    private PaymentDtos() {
    }

    public record InitiatePaymentResponse(
            Long paymentId,
            String txnRef,
            String provider,
            Long amount,
            String paymentUrl,
            Instant expiresAt
    ) {
    }

    public record CallbackResponse(
            String txnRef,
            PaymentStatus paymentStatus,
            boolean idempotent,
            String message
    ) {
    }

    public record MarkRefundedRequest(
            @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
            String note
    ) {
    }

    public record PaymentResponse(
            Long id,
            Long orderId,
            String provider,
            String txnRef,
            Long amount,
            PaymentStatus status,
            String providerTxnNo,
            String note,
            Instant createdAt,
            Instant updatedAt
    ) {
        public static PaymentResponse from(Payment p) {
            return new PaymentResponse(
                    p.getId(),
                    p.getOrderId(),
                    p.getProvider(),
                    p.getTxnRef(),
                    p.getAmount(),
                    p.getStatus(),
                    p.getProviderTxnNo(),
                    p.getNote(),
                    p.getCreatedAt(),
                    p.getUpdatedAt()
            );
        }
    }
}
