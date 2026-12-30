package com.example.mini_ecommerce.payment.gateway;

import com.example.mini_ecommerce.order.entity.Order;
import com.example.mini_ecommerce.payment.entity.Payment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Map;

// Cổng thanh toán giả lập (HMAC-SHA256) phục vụ dev/test không cần mạng
@Component
public class MockPaymentGateway implements PaymentGateway {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private final byte[] secretBytes;
    private final String baseUrl;

    public MockPaymentGateway(
            @Value("${app.jwt.secret:change-this-secret-key-to-at-least-32-bytes-long}") String secret,
            @Value("${server.port:8080}") int serverPort
    ) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.baseUrl = "http://localhost:" + serverPort + "/api/v1/payments/mock/callback";
    }

    @Override
    public String providerName() {
        return "MOCK";
    }

    @Override
    public PaymentUrl createPayment(Order order, Payment payment, Instant expiresAt) {
        String providerTxnNo = "MOCK-" + payment.getTxnRef();
        String sig = sign(payment.getTxnRef(), payment.getAmount(), "SUCCESS", providerTxnNo);
        String url = baseUrl
                + "?txnRef=" + payment.getTxnRef()
                + "&amount=" + payment.getAmount()
                + "&status=SUCCESS"
                + "&providerTxnNo=" + providerTxnNo
                + "&signature=" + sig;
        return new PaymentUrl(url, expiresAt);
    }

    @Override
    public CallbackResult verifyCallback(Map<String, String> params) {
        String txnRef = params.getOrDefault("txnRef", "");
        String amountStr = params.getOrDefault("amount", "-1");
        String status = params.getOrDefault("status", "");
        String providerTxnNo = params.getOrDefault("providerTxnNo", "");
        String signature = params.getOrDefault("signature", "");

        long amount;
        try {
            amount = Long.parseLong(amountStr);
        } catch (NumberFormatException ex) {
            return new CallbackResult(false, false, txnRef, -1L, providerTxnNo);
        }

        String expected = sign(txnRef, amount, status, providerTxnNo);
        boolean valid = MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
        );
        boolean success = valid && "SUCCESS".equalsIgnoreCase(status);
        return new CallbackResult(valid, success, txnRef, amount, providerTxnNo);
    }

    public String sign(String txnRef, long amount, String status, String providerTxnNo) {
        String data = txnRef + "|" + amount + "|" + status + "|" + providerTxnNo;
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secretBytes, HMAC_ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Không thể ký callback thanh toán", ex);
        }
    }
}
