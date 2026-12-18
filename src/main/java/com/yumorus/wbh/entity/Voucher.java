package com.yumorus.wbh.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Ma khuyen mai do Shop tao, chi ap dung cho san pham cua shop do. */
@Entity
@Table(name = "vouchers", uniqueConstraints = @UniqueConstraint(columnNames = {"shop_id", "code"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Voucher {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @Column(nullable = false, length = 30)
    private String code;

    @Column(length = 255)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 10)
    private DiscountType discountType;

    /** PERCENT: 1-100 (%); FIXED: so tien (VND). */
    @Column(name = "discount_value", nullable = false, precision = 18, scale = 0)
    private BigDecimal discountValue;

    @Builder.Default
    @Column(name = "min_order_value", nullable = false, precision = 18, scale = 0)
    private BigDecimal minOrderValue = BigDecimal.ZERO;

    /** Muc giam toi da (chi dung cho PERCENT, null = khong gioi han). */
    @Column(name = "max_discount", precision = 18, scale = 0)
    private BigDecimal maxDiscount;

    @Column(nullable = false)
    private Integer quantity;

    @Builder.Default
    @Column(name = "used_count", nullable = false)
    private Integer usedCount = 0;

    @Column(name = "start_date", nullable = false)
    private LocalDateTime startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDateTime endDate;

    @Builder.Default
    @Column(nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Transient
    public String getStatusLabel() {
        LocalDateTime now = LocalDateTime.now();
        if (!active) return "Đã tắt";
        if (now.isBefore(startDate)) return "Sắp diễn ra";
        if (now.isAfter(endDate)) return "Hết hạn";
        if (usedCount >= quantity) return "Hết lượt";
        return "Đang chạy";
    }

    @Transient
    public boolean isUsable() {
        return "Đang chạy".equals(getStatusLabel());
    }
}
