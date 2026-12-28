package com.example.mini_ecommerce.voucher.dto;

import com.example.mini_ecommerce.voucher.entity.Voucher;
import com.example.mini_ecommerce.voucher.entity.VoucherType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class VoucherDtos {

    private VoucherDtos() {
    }

    public record CreateVoucherRequest(
            @NotBlank(message = "Mã voucher không được để trống")
            @Size(max = 50, message = "Mã voucher tối đa 50 ký tự")
            String code,

            @NotNull(message = "Loại voucher không được để trống")
            VoucherType type,

            @NotNull(message = "Giá trị giảm không được để trống")
            @Min(value = 1, message = "Giá trị giảm phải lớn hơn 0")
            Long value,

            @Min(value = 0, message = "Giảm tối đa phải >= 0")
            Long maxDiscount,

            @Min(value = 0, message = "Đơn tối thiểu phải >= 0")
            Long minOrderAmount,

            @NotNull(message = "Số lượt sử dụng không được để trống")
            @Min(value = 1, message = "Số lượt sử dụng phải >= 1")
            Integer usageLimit,

            @Min(value = 1, message = "Số lượt mỗi người phải >= 1")
            Integer perUserLimit,

            Long categoryId,

            @NotNull(message = "Thời gian bắt đầu không được để trống")
            Instant startsAt,

            @NotNull(message = "Thời gian kết thúc không được để trống")
            Instant expiresAt
    ) {
    }

    public record UpdateVoucherRequest(
            @NotNull(message = "Loại voucher không được để trống")
            VoucherType type,

            @NotNull(message = "Giá trị giảm không được để trống")
            @Min(value = 1, message = "Giá trị giảm phải lớn hơn 0")
            Long value,

            @Min(value = 0, message = "Giảm tối đa phải >= 0")
            Long maxDiscount,

            @Min(value = 0, message = "Đơn tối thiểu phải >= 0")
            Long minOrderAmount,

            @NotNull(message = "Số lượt sử dụng không được để trống")
            @Min(value = 1, message = "Số lượt sử dụng phải >= 1")
            Integer usageLimit,

            @Min(value = 1, message = "Số lượt mỗi người phải >= 1")
            Integer perUserLimit,

            Long categoryId,

            @NotNull(message = "Thời gian bắt đầu không được để trống")
            Instant startsAt,

            @NotNull(message = "Thời gian kết thúc không được để trống")
            Instant expiresAt,

            Boolean active
    ) {
    }

    public record PreviewVoucherRequest(
            @NotBlank(message = "Mã voucher không được để trống")
            String code
    ) {
    }

    public record VoucherPreviewResponse(
            boolean valid,
            String code,
            long subtotal,
            long discountAmount,
            long totalAmount
    ) {
    }

    public record VoucherResponse(
            Long id,
            String code,
            VoucherType type,
            Long value,
            Long maxDiscount,
            Long minOrderAmount,
            Integer usageLimit,
            Integer usedCount,
            Integer perUserLimit,
            Long categoryId,
            Instant startsAt,
            Instant expiresAt,
            boolean active
    ) {
        public static VoucherResponse from(Voucher v) {
            return new VoucherResponse(
                    v.getId(),
                    v.getCode(),
                    v.getType(),
                    v.getValue(),
                    v.getMaxDiscount(),
                    v.getMinOrderAmount(),
                    v.getUsageLimit(),
                    v.getUsedCount(),
                    v.getPerUserLimit(),
                    v.getCategoryId(),
                    v.getStartsAt(),
                    v.getExpiresAt(),
                    v.isActive()
            );
        }
    }
}
