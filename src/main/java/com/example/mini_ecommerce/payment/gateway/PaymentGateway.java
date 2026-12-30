package com.example.mini_ecommerce.payment.gateway;

import com.example.mini_ecommerce.order.entity.Order;
import com.example.mini_ecommerce.payment.entity.Payment;

import java.time.Instant;
import java.util.Map;

public interface PaymentGateway {

    String providerName();

    PaymentUrl createPayment(Order order, Payment payment, Instant expiresAt);

    CallbackResult verifyCallback(Map<String, String> params);

    record PaymentUrl(String url, Instant expiresAt) {
    }

    record CallbackResult(
            boolean signatureValid,
            boolean success,
            String txnRef,
            long amount,
            String providerTxnNo
    ) {
    }
}
