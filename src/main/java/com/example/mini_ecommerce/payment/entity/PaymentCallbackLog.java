package com.example.mini_ecommerce.payment.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "payment_callback_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentCallbackLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "txn_ref", nullable = false, length = 100)
    private String txnRef;

    @Column(nullable = false, columnDefinition = "text")
    private String payload;

    @Column(name = "signature_valid", nullable = false)
    private boolean signatureValid;

    @Column(name = "received_at", nullable = false, updatable = false)
    private Instant receivedAt;

    public PaymentCallbackLog(String txnRef, String payload, boolean signatureValid, Instant receivedAt) {
        this.txnRef = txnRef;
        this.payload = payload;
        this.signatureValid = signatureValid;
        this.receivedAt = receivedAt;
    }
}
