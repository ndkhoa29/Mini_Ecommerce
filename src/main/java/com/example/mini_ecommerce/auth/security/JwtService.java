package com.example.mini_ecommerce.auth.security;

import com.example.mini_ecommerce.auth.config.JwtProperties;
import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import com.example.mini_ecommerce.user.entity.UserRole;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Xử lý JWT HS256 bằng thư viện chuẩn JDK (không cần thư viện ngoài).
 * Định dạng token (RFC 7519): Base64URL(header).Base64URL(payload).Base64URL(signature)
 */
@Service
public class JwtService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
    private static final long CLOCK_SKEW_SECONDS = 30L;
    private static final int MIN_SECRET_BYTES = 32;
    private static final Pattern JSON_FIELD_PATTERN =
            Pattern.compile("\"([^\"]+)\"\\s*:\\s*(?:\"([^\"]*)\"|(-?\\d+))");

    private final byte[] secretBytes;
    private final String issuer;
    private final long ttlSeconds;
    private final Clock clock;

    public JwtService(JwtProperties properties, Clock clock) {
        if (properties.secret() == null ||
                properties.secret().getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("JWT_SECRET phải dài tối thiểu " + MIN_SECRET_BYTES + " bytes");
        }
        this.secretBytes = properties.secret().getBytes(StandardCharsets.UTF_8);
        this.issuer = properties.issuer();
        this.ttlSeconds = properties.ttlMinutes() * 60L;
        this.clock = clock;
    }

    public String generateToken(Long userId, UserRole role) {
        long nowEpoch = Instant.now(clock).getEpochSecond();
        long expEpoch = nowEpoch + ttlSeconds;

        String payloadJson = "{\"sub\":\"" + userId
                + "\",\"role\":\"" + role.name()
                + "\",\"iss\":\"" + escapeJson(issuer)
                + "\",\"iat\":" + nowEpoch
                + ",\"exp\":" + expEpoch + "}";

        String encodedHeader = base64UrlEncode(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
        String encodedPayload = base64UrlEncode(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signingInput = encodedHeader + "." + encodedPayload;
        String encodedSignature = base64UrlEncode(hmacSha256(signingInput));
        return signingInput + "." + encodedSignature;
    }

    public JwtUserPrincipal parseAndValidate(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw invalidToken("Token sai định dạng");
        }

        // 1. Kiểm tra chữ ký HMAC-SHA256 theo thời gian hằng
        String signingInput = parts[0] + "." + parts[1];
        byte[] expectedSig = hmacSha256(signingInput);
        byte[] actualSig;
        try {
            actualSig = Base64.getUrlDecoder().decode(parts[2]);
        } catch (IllegalArgumentException ex) {
            throw invalidToken("Chữ ký token không hợp lệ");
        }
        if (!MessageDigest.isEqual(expectedSig, actualSig)) {
            throw invalidToken("Chữ ký token không khớp");
        }

        // 2. Kiểm tra thuật toán trong header
        Map<String, String> header = parseSimpleJson(base64UrlDecodeString(parts[0]));
        if (!"HS256".equals(header.get("alg"))) {
            throw invalidToken("Thuật toán JWT không được hỗ trợ");
        }

        // 3. Kiểm tra claims: iss, exp, sub, role
        Map<String, String> claims = parseSimpleJson(base64UrlDecodeString(parts[1]));
        if (!issuer.equals(claims.get("iss"))) {
            throw invalidToken("Issuer không hợp lệ");
        }

        long nowEpoch = Instant.now(clock).getEpochSecond();
        long expEpoch = parseLongClaim(claims.get("exp"), "exp");
        if (nowEpoch - CLOCK_SKEW_SECONDS >= expEpoch) {
            throw invalidToken("Token đã hết hạn");
        }

        Long userId = parseLongClaim(claims.get("sub"), "sub");
        UserRole role;
        try {
            role = UserRole.valueOf(claims.get("role"));
        } catch (Exception ex) {
            throw invalidToken("Role trong token không hợp lệ");
        }

        return new JwtUserPrincipal(userId, role);
    }

    public long getExpiresInSeconds() {
        return ttlSeconds;
    }

    private byte[] hmacSha256(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secretBytes, HMAC_ALGORITHM));
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Không thể ký HMAC-SHA256", ex);
        }
    }

    private static String base64UrlEncode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String base64UrlDecodeString(String value) {
        try {
            return new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            throw invalidToken("Base64 của token không hợp lệ");
        }
    }

    private static Map<String, String> parseSimpleJson(String json) {
        Map<String, String> map = new HashMap<>();
        Matcher matcher = JSON_FIELD_PATTERN.matcher(json);
        while (matcher.find()) {
            String key = matcher.group(1);
            String val = matcher.group(2) != null ? matcher.group(2) : matcher.group(3);
            map.put(key, val);
        }
        return map;
    }

    private static long parseLongClaim(String value, String claimName) {
        if (value == null) {
            throw invalidToken("Thiếu claim: " + claimName);
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            throw invalidToken("Claim không hợp lệ: " + claimName);
        }
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static BusinessException invalidToken(String detail) {
        return new BusinessException(ErrorCode.AUTH_002, detail);
    }
}
