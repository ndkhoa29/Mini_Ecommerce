package com.example.mini_ecommerce.order.util;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderCodeGeneratorTest {

    private static final Pattern ORDER_CODE_PATTERN = Pattern.compile("^ORD-261230-[A-Z0-9]{6}$");

    @Test
    void generatesExpectedFormatInUtc() {
        Instant fixed = Instant.parse("2026-12-30T02:00:00Z");
        String code = OrderCodeGenerator.generate(fixed);
        assertTrue(ORDER_CODE_PATTERN.matcher(code).matches(), "Unexpected code format: " + code);
    }
}
