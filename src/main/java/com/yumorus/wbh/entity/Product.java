package com.yumorus.wbh.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    /** Shop (Vendor) ban san pham; null = san pham cua he thong/Admin. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id")
    private Shop shop;

    @Column(name = "description", columnDefinition = "NVARCHAR(MAX)")
    private String description;

    @Column(length = 50)
    private String sku;

    @Column(nullable = false)
    @Builder.Default
    private Integer quantity = 0;

    @Column(name = "stock_quantity", nullable = false)
    @Builder.Default
    private Integer stockQuantity = 0;

    @Column(nullable = false, precision = 18, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    @Builder.Default
    private Integer discount = 0;

    @Column(name = "date_created", nullable = false, updatable = false)
    private LocalDateTime dateCreated;

    @Column(name = "image_location", length = 500)
    private String imageLocation;

    @PrePersist
    protected void onCreate() {
        if (this.dateCreated == null) {
            this.dateCreated = LocalDateTime.now();
        }
    }

    @Transient
    public BigDecimal getPriceAfterDiscount() {
        if (this.price == null) {
            return BigDecimal.ZERO;
        }
        if (this.discount != null && this.discount > 0) {
            BigDecimal factor = BigDecimal.valueOf(100 - this.discount)
                    .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            return this.price.multiply(factor).setScale(0, RoundingMode.HALF_UP);
        }
        return this.price;
    }

    @Transient
    public boolean isOutOfStock() {
        return this.quantity == null || this.quantity <= 0;
    }

    @Transient
    public boolean hasDiscount() {
        return this.discount != null && this.discount > 0;
    }
}
