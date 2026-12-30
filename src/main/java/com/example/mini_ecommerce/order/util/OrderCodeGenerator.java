package com.example.mini_ecommerce.order.util;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

// Sinh mã đơn hàng dạng ORD-YYMMDD-XXXXXX (6 ký tự chữ và số ngẫu nhiên)
public final class OrderCodeGenerator {

    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int SUFFIX_LENGTH = 6;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyMMdd")
            .withZone(ZoneOffset.UTC);
    private static final SecureRandom RANDOM = new SecureRandom();

    private OrderCodeGenerator() {
    }

    public static String generate(Clock clock) {
        return generate(Instant.now(clock));
    }

    public static String generate(Instant now) {
        String datePart = DATE_FORMAT.format(now);
        StringBuilder suffix = new StringBuilder(SUFFIX_LENGTH);
        for (int i = 0; i < SUFFIX_LENGTH; i++) {
            suffix.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return "ORD-" + datePart + "-" + suffix;
    }
}
