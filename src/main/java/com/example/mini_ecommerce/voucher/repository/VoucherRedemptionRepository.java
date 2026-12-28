package com.example.mini_ecommerce.voucher.repository;

import com.example.mini_ecommerce.voucher.entity.VoucherRedemption;
import com.example.mini_ecommerce.voucher.entity.VoucherRedemptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VoucherRedemptionRepository extends JpaRepository<VoucherRedemption, Long> {

    long countByVoucherIdAndUserIdAndStatus(Long voucherId, Long userId, VoucherRedemptionStatus status);

    Optional<VoucherRedemption> findByVoucherIdAndOrderId(Long voucherId, Long orderId);
}
