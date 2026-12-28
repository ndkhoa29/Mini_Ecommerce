package com.example.mini_ecommerce.voucher.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(
        name = "voucher_redemptions",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_voucher_redemptions_voucher_order",
                columnNames = {"voucher_id", "order_id"}
        )
)
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class VoucherRedemption {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "voucher_id", nullable = false)
    private Long voucherId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VoucherRedemptionStatus status = VoucherRedemptionStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public VoucherRedemption(Long voucherId, Long userId, Long orderId, Instant createdAt) {
        this.voucherId = voucherId;
        this.userId = userId;
        this.orderId = orderId;
        this.status = VoucherRedemptionStatus.ACTIVE;
        this.createdAt = createdAt;
    }
}
