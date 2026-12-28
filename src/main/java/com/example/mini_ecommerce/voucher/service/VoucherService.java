package com.example.mini_ecommerce.voucher.service;

import com.example.mini_ecommerce.cart.dto.CartDtos.CartResponse;
import com.example.mini_ecommerce.cart.service.CartService;
import com.example.mini_ecommerce.common.exception.BusinessException;
import com.example.mini_ecommerce.common.exception.ErrorCode;
import com.example.mini_ecommerce.voucher.dto.VoucherDtos.CreateVoucherRequest;
import com.example.mini_ecommerce.voucher.dto.VoucherDtos.UpdateVoucherRequest;
import com.example.mini_ecommerce.voucher.dto.VoucherDtos.VoucherPreviewResponse;
import com.example.mini_ecommerce.voucher.dto.VoucherDtos.VoucherResponse;
import com.example.mini_ecommerce.voucher.entity.Voucher;
import com.example.mini_ecommerce.voucher.entity.VoucherRedemption;
import com.example.mini_ecommerce.voucher.entity.VoucherRedemptionStatus;
import com.example.mini_ecommerce.voucher.repository.VoucherRedemptionRepository;
import com.example.mini_ecommerce.voucher.repository.VoucherRepository;
import com.example.mini_ecommerce.voucher.service.DiscountCalculator.DiscountLine;
import com.example.mini_ecommerce.voucher.service.DiscountCalculator.DiscountResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VoucherService {

    private final VoucherRepository voucherRepository;
    private final VoucherRedemptionRepository redemptionRepository;
    private final CartService cartService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<VoucherResponse> listAll() {
        return voucherRepository.findAll().stream()
                .map(VoucherResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public VoucherResponse getById(Long id) {
        return VoucherResponse.from(findVoucherById(id));
    }

    @Transactional
    public VoucherResponse create(CreateVoucherRequest request) {
        String code = normalizeCode(request.code());
        validateDateRange(request.startsAt(), request.expiresAt());
        if (voucherRepository.existsByCode(code)) {
            throw new BusinessException(ErrorCode.REQ_001, "Mã voucher đã tồn tại: " + code);
        }

        Voucher voucher = new Voucher(
                code,
                request.type(),
                request.value(),
                request.maxDiscount(),
                request.minOrderAmount(),
                request.usageLimit(),
                request.perUserLimit(),
                request.categoryId(),
                request.startsAt(),
                request.expiresAt()
        );
        return VoucherResponse.from(voucherRepository.save(voucher));
    }

    @Transactional
    public VoucherResponse update(Long id, UpdateVoucherRequest request) {
        Voucher voucher = findVoucherById(id);
        validateDateRange(request.startsAt(), request.expiresAt());
        if (request.usageLimit() < voucher.getUsedCount()) {
            throw new BusinessException(ErrorCode.REQ_001,
                    "usageLimit không được nhỏ hơn số lượt đã dùng (" + voucher.getUsedCount() + ")");
        }

        voucher.setType(request.type());
        voucher.setValue(request.value());
        voucher.setMaxDiscount(request.maxDiscount());
        voucher.setMinOrderAmount(request.minOrderAmount() != null ? request.minOrderAmount() : 0L);
        voucher.setUsageLimit(request.usageLimit());
        voucher.setPerUserLimit(request.perUserLimit() != null ? request.perUserLimit() : 1);
        voucher.setCategoryId(request.categoryId());
        voucher.setStartsAt(request.startsAt());
        voucher.setExpiresAt(request.expiresAt());
        if (request.active() != null) {
            voucher.setActive(request.active());
        }
        return VoucherResponse.from(voucher);
    }

    @Transactional
    public void deactivate(Long id) {
        Voucher voucher = findVoucherById(id);
        voucher.setActive(false);
    }

    // Xem thử mức giảm giá trên giỏ hàng hiện tại (không giữ lượt)
    @Transactional(readOnly = true)
    public VoucherPreviewResponse previewForCart(Long userId, String rawCode) {
        CartResponse cart = cartService.getCart(userId);
        if (cart.items().isEmpty()) {
            throw new BusinessException(ErrorCode.CRT_001, "Giỏ hàng trống");
        }

        String code = normalizeCode(rawCode);
        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.VCH_004, "Voucher không tồn tại: " + code));

        List<DiscountLine> lines = cart.items().stream()
                .map(item -> new DiscountLine(item.categoryId(), item.unitPrice(), item.quantity()))
                .toList();

        long userUsed = redemptionRepository.countByVoucherIdAndUserIdAndStatus(
                voucher.getId(), userId, VoucherRedemptionStatus.ACTIVE);

        DiscountResult result = DiscountCalculator.calculate(lines, voucher, userUsed, Instant.now(clock));
        return new VoucherPreviewResponse(true, voucher.getCode(), result.subtotal(), result.discountAmount(), result.totalAmount());
    }

    // Giữ lượt voucher khi checkout (chạy chung transaction với tạo đơn)
    @Transactional
    public AppliedVoucher applyAndRedeem(String rawCode, Long userId, Long orderId, List<DiscountLine> lines) {
        String code = normalizeCode(rawCode);
        Voucher voucher = voucherRepository.findByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.VCH_004, "Voucher không tồn tại: " + code));

        long userUsed = redemptionRepository.countByVoucherIdAndUserIdAndStatus(
                voucher.getId(), userId, VoucherRedemptionStatus.ACTIVE);

        DiscountResult result = DiscountCalculator.calculate(lines, voucher, userUsed, Instant.now(clock));
        voucher.setUsedCount(voucher.getUsedCount() + 1);
        redemptionRepository.save(new VoucherRedemption(voucher.getId(), userId, orderId, Instant.now(clock)));

        return new AppliedVoucher(voucher.getId(), voucher.getCode(), result.discountAmount());
    }

    // Hoàn lại lượt voucher khi đơn bị hủy hoặc hết hạn
    @Transactional
    public void releaseRedemption(Long voucherId, Long orderId) {
        if (voucherId == null) {
            return;
        }
        VoucherRedemption redemption = redemptionRepository.findByVoucherIdAndOrderId(voucherId, orderId)
                .orElse(null);
        if (redemption == null || redemption.getStatus() == VoucherRedemptionStatus.RELEASED) {
            return;
        }
        redemption.setStatus(VoucherRedemptionStatus.RELEASED);
        Voucher voucher = findVoucherById(voucherId);
        if (voucher.getUsedCount() > 0) {
            voucher.setUsedCount(voucher.getUsedCount() - 1);
        }
    }

    public record AppliedVoucher(Long voucherId, String code, long discountAmount) {
    }

    private Voucher findVoucherById(Long id) {
        return voucherRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.VCH_004, "Không tìm thấy voucher id=" + id));
    }

    private String normalizeCode(String rawCode) {
        return rawCode.trim().toUpperCase();
    }

    private void validateDateRange(Instant startsAt, Instant expiresAt) {
        if (!expiresAt.isAfter(startsAt)) {
            throw new BusinessException(ErrorCode.REQ_001, "Thời gian kết thúc phải sau thời gian bắt đầu");
        }
    }
}
