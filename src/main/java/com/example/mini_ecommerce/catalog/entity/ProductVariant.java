package com.example.mini_ecommerce.catalog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.HashMap;
import java.util.Map;

@Entity
@Table(name = "product_variants")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, unique = true, length = 100)
    private String sku;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> attributes = new HashMap<>();

    @Column(nullable = false)
    private Long price;

    @Column(name = "stock_on_hand", nullable = false)
    private Integer stockOnHand = 0;

    @Column(name = "stock_reserved", nullable = false)
    private Integer stockReserved = 0;

    @Version
    @Column(nullable = false)
    private Integer version;

    @Column(nullable = false)
    private boolean active = true;

    public ProductVariant(
            Product product,
            String sku,
            Map<String, Object> attributes,
            Long price,
            Integer stockOnHand
    ) {
        this.product = product;
        this.sku = sku;
        this.attributes = attributes != null ? new HashMap<>(attributes) : new HashMap<>();
        this.price = price;
        this.stockOnHand = stockOnHand != null ? stockOnHand : 0;
        this.stockReserved = 0;
        this.active = true;
    }

    public int getAvailableStock() {
        return stockOnHand - stockReserved;
    }
}
