package com.example.mini_ecommerce.payment.gateway;

import com.example.mini_ecommerce.payment.gateway.PaymentGateway.CallbackResult;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MockPaymentGatewayTest {

    private final MockPaymentGateway gateway =
            new MockPaymentGateway("test-secret-key-with-at-least-32-bytes!!", 8080);

    @Test
    void acceptsValidSignedSuccessCallback() {
        String txnRef = "ORD-261230-ABC123-1";
        long amount = 250_000L;
        String providerTxnNo = "MOCK-" + txnRef;
        String sig = gateway.sign(txnRef, amount, "SUCCESS", providerTxnNo);

        CallbackResult result = gateway.verifyCallback(Map.of(
                "txnRef", txnRef,
                "amount", String.valueOf(amount),
                "status", "SUCCESS",
                "providerTxnNo", providerTxnNo,
                "signature", sig
        ));

        assertTrue(result.signatureValid());
        assertTrue(result.success());
        assertEquals(txnRef, result.txnRef());
        assertEquals(amount, result.amount());
    }

    @Test
    void rejectsTamperedAmountOrSignature() {
        String txnRef = "ORD-261230-ABC123-1";
        String providerTxnNo = "MOCK-" + txnRef;
        String sig = gateway.sign(txnRef, 250_000L, "SUCCESS", providerTxnNo);

        CallbackResult result = gateway.verifyCallback(Map.of(
                "txnRef", txnRef,
                "amount", "1000",
                "status", "SUCCESS",
                "providerTxnNo", providerTxnNo,
                "signature", sig
        ));

        assertFalse(result.signatureValid());
        assertFalse(result.success());
    }
}
