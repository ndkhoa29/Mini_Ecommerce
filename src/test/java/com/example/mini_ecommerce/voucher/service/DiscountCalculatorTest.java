package com.example.mini_ecommerce.voucher.service;

import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import com.example.mini_ecommerce.voucher.entity.Voucher;
import com.example.mini_ecommerce.voucher.entity.VoucherType;
import com.example.mini_ecommerce.voucher.service.DiscountCalculator.DiscountLine;
import com.example.mini_ecommerce.voucher.service.DiscountCalculator.DiscountResult;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DiscountCalculatorTest {

    private static final Instant NOW = Instant.parse("2026-12-28T10:00:00Z");

    private Voucher percentVoucher(long value, Long maxDiscount, long minOrder, Long categoryId) {
        return new Voucher(
                "SALE" + value,
                VoucherType.PERCENT,
                value,
                maxDiscount,
                minOrder,
                100,
                1,
                categoryId,
                NOW.minusSeconds(3600),
                NOW.plusSeconds(3600)
        );
    }

    private Voucher fixedVoucher(long value, long minOrder, Long categoryId) {
        return new Voucher(
                "FIX" + value,
                VoucherType.FIXED,
                value,
                null,
                minOrder,
                100,
                1,
                categoryId,
                NOW.minusSeconds(3600),
                NOW.plusSeconds(3600)
        );
    }

    @Test
    void percentDiscountFloorsResult() {
        // 10% của 199_999 = 19_999.9 -> làm tròn xuống 19_999
        Voucher voucher = percentVoucher(10, null, 0, null);
        List<DiscountLine> lines = List.of(new DiscountLine(1L, 199_999L, 1));

        DiscountResult result = DiscountCalculator.calculate(lines, voucher, 0, NOW);

        assertEquals(199_999L, result.subtotal());
        assertEquals(19_999L, result.discountAmount());
        assertEquals(180_000L, result.totalAmount());
    }

    @Test
    void percentDiscountIsCappedByMaxDiscount() {
        Voucher voucher = percentVoucher(50, 100_000L, 0, null);
        List<DiscountLine> lines = List.of(new DiscountLine(1L, 500_000L, 1));

        DiscountResult result = DiscountCalculator.calculate(lines, voucher, 0, NOW);

        assertEquals(100_000L, result.discountAmount());
        assertEquals(400_000L, result.totalAmount());
    }

    @Test
    void fixedDiscountNeverExceedsOrderTotal() {
        Voucher voucher = fixedVoucher(500_000L, 0, null);
        List<DiscountLine> lines = List.of(new DiscountLine(1L, 200_000L, 1));

        DiscountResult result = DiscountCalculator.calculate(lines, voucher, 0, NOW);

        assertEquals(200_000L, result.discountAmount());
        assertEquals(0L, result.totalAmount());
    }

    @Test
    void categoryVoucherOnlyDiscountsMatchingCategoryLines() {
        Voucher voucher = percentVoucher(10, null, 300_000L, 2L);
        List<DiscountLine> lines = List.of(
                new DiscountLine(1L, 200_000L, 1),
                new DiscountLine(2L, 150_000L, 2)
        );

        DiscountResult result = DiscountCalculator.calculate(lines, voucher, 0, NOW);

        // subtotal = 500_000 (đạt min 300_000), nhưng giảm 10% chỉ tính trên danh mục 2 (300_000) -> 30_000
        assertEquals(500_000L, result.subtotal());
        assertEquals(30_000L, result.discountAmount());
        assertEquals(470_000L, result.totalAmount());
    }

    @Test
    void categoryVoucherRejectsWhenNoMatchingItems() {
        Voucher voucher = percentVoucher(10, null, 0, 99L);
        List<DiscountLine> lines = List.of(new DiscountLine(1L, 200_000L, 1));

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> DiscountCalculator.calculate(lines, voucher, 0, NOW)
        );
        assertEquals(ErrorCode.VCH_006, ex.getErrorCode());
    }

    @Test
    void rejectsAtExactExpiryTime() {
        Voucher voucher = fixedVoucher(10_000L, 0, null);
        voucher.setExpiresAt(NOW);
        List<DiscountLine> lines = List.of(new DiscountLine(1L, 100_000L, 1));

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> DiscountCalculator.calculate(lines, voucher, 0, NOW)
        );
        assertEquals(ErrorCode.VCH_001, ex.getErrorCode());
    }

    @Test
    void rejectsWhenUsageLimitReached() {
        Voucher voucher = fixedVoucher(10_000L, 0, null);
        voucher.setUsedCount(voucher.getUsageLimit());
        List<DiscountLine> lines = List.of(new DiscountLine(1L, 100_000L, 1));

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> DiscountCalculator.calculate(lines, voucher, 0, NOW)
        );
        assertEquals(ErrorCode.VCH_002, ex.getErrorCode());
    }

    @Test
    void rejectsWhenBelowMinOrderAmount() {
        Voucher voucher = fixedVoucher(10_000L, 300_000L, null);
        List<DiscountLine> lines = List.of(new DiscountLine(1L, 250_000L, 1));

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> DiscountCalculator.calculate(lines, voucher, 0, NOW)
        );
        assertEquals(ErrorCode.VCH_003, ex.getErrorCode());
    }

    @Test
    void rejectsWhenPerUserLimitReached() {
        Voucher voucher = fixedVoucher(10_000L, 0, null);
        List<DiscountLine> lines = List.of(new DiscountLine(1L, 100_000L, 1));

        BusinessException ex = assertThrows(
                BusinessException.class,
                () -> DiscountCalculator.calculate(lines, voucher, 1, NOW)
        );
        assertEquals(ErrorCode.VCH_005, ex.getErrorCode());
    }
}
