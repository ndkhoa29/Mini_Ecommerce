package com.example.mini_ecommerce.voucher.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "vouchers")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Voucher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VoucherType type;

    @Column(nullable = false)
    private Long value;

    @Column(name = "max_discount")
    private Long maxDiscount;

    @Column(name = "min_order_amount", nullable = false)
    private Long minOrderAmount = 0L;

    @Column(name = "usage_limit", nullable = false)
    private Integer usageLimit;

    @Column(name = "used_count", nullable = false)
    private Integer usedCount = 0;

    @Column(name = "per_user_limit", nullable = false)
    private Integer perUserLimit = 1;

    @Column(name = "category_id")
    private Long categoryId;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    @Column(nullable = false)
    private Integer version;

    public Voucher(
            String code,
            VoucherType type,
            Long value,
            Long maxDiscount,
            Long minOrderAmount,
            Integer usageLimit,
            Integer perUserLimit,
            Long categoryId,
            Instant startsAt,
            Instant expiresAt
    ) {
        this.code = code;
        this.type = type;
        this.value = value;
        this.maxDiscount = maxDiscount;
        this.minOrderAmount = minOrderAmount != null ? minOrderAmount : 0L;
        this.usageLimit = usageLimit;
        this.usedCount = 0;
        this.perUserLimit = perUserLimit != null ? perUserLimit : 1;
        this.categoryId = categoryId;
        this.startsAt = startsAt;
        this.expiresAt = expiresAt;
        this.active = true;
    }
}
