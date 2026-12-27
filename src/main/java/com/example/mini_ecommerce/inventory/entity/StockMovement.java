package com.example.mini_ecommerce.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "stock_movements")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "variant_id", nullable = false)
    private Long variantId;

    @Column(name = "order_id")
    private Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StockMovementType type;

    @Column(name = "qty_delta", nullable = false)
    private Integer qtyDelta;

    @Column(name = "on_hand_after", nullable = false)
    private Integer onHandAfter;

    @Column(name = "reserved_after", nullable = false)
    private Integer reservedAfter;

    @Column(columnDefinition = "text")
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public StockMovement(
            Long variantId,
            Long orderId,
            StockMovementType type,
            Integer qtyDelta,
            Integer onHandAfter,
            Integer reservedAfter,
            String note,
            Instant createdAt
    ) {
        this.variantId = variantId;
        this.orderId = orderId;
        this.type = type;
        this.qtyDelta = qtyDelta;
        this.onHandAfter = onHandAfter;
        this.reservedAfter = reservedAfter;
        this.note = note;
        this.createdAt = createdAt;
    }
}
