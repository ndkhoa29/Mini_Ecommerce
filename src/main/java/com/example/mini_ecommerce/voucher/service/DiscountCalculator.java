package com.example.mini_ecommerce.voucher.service;

import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import com.example.mini_ecommerce.voucher.entity.Voucher;
import com.example.mini_ecommerce.voucher.entity.VoucherType;

import java.time.Instant;
import java.util.List;

// Hàm thuần tính giảm giá voucher (không phụ thuộc DB để dễ unit test)
public final class DiscountCalculator {

    private DiscountCalculator() {
    }

    public record DiscountLine(Long categoryId, long unitPrice, int quantity) {
        public long lineTotal() {
            return unitPrice * quantity;
        }
    }

    public record DiscountResult(long subtotal, long discountAmount, long totalAmount) {
    }

    public static DiscountResult calculate(
            List<DiscountLine> lines,
            Voucher voucher,
            long userActiveRedemptions,
            Instant now
    ) {
        long subtotal = lines.stream().mapToLong(DiscountLine::lineTotal).sum();

        // Kiểm tra hiệu lực và thời gian áp dụng: startsAt <= now < expiresAt
        if (!voucher.isActive()
                || now.isBefore(voucher.getStartsAt())
                || !now.isBefore(voucher.getExpiresAt())) {
            throw new BusinessException(ErrorCode.VCH_001, "Voucher đã hết hạn hoặc chưa đến thời gian áp dụng");
        }

        if (voucher.getUsedCount() >= voucher.getUsageLimit()) {
            throw new BusinessException(ErrorCode.VCH_002, "Voucher đã hết lượt sử dụng");
        }

        if (subtotal < voucher.getMinOrderAmount()) {
            throw new BusinessException(ErrorCode.VCH_003,
                    "Đơn hàng tối thiểu " + voucher.getMinOrderAmount() + " để áp dụng voucher");
        }

        if (userActiveRedemptions >= voucher.getPerUserLimit()) {
            throw new BusinessException(ErrorCode.VCH_005, "Bạn đã sử dụng hết lượt voucher này");
        }

        long eligibleBase = subtotal;
        if (voucher.getCategoryId() != null) {
            eligibleBase = lines.stream()
                    .filter(line -> voucher.getCategoryId().equals(line.categoryId()))
                    .mapToLong(DiscountLine::lineTotal)
                    .sum();
            if (eligibleBase <= 0) {
                throw new BusinessException(ErrorCode.VCH_006,
                        "Voucher không áp dụng cho sản phẩm trong giỏ hàng");
            }
        }

        long discount;
        if (voucher.getType() == VoucherType.PERCENT) {
            // Làm tròn xuống theo số nguyên VND
            discount = (eligibleBase * voucher.getValue()) / 100L;
            if (voucher.getMaxDiscount() != null && discount > voucher.getMaxDiscount()) {
                discount = voucher.getMaxDiscount();
            }
        } else {
            discount = voucher.getValue();
        }

        discount = Math.max(0L, Math.min(discount, eligibleBase));
        long totalAmount = subtotal - discount;
        return new DiscountResult(subtotal, discount, totalAmount);
    }
}
