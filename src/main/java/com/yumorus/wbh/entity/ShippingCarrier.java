package com.yumorus.wbh.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Nha van chuyen (ten, phi ship). Tao toi thieu de trang Thanh toan chon duoc nha van chuyen.
 * Phan quan ly (them/sua/xoa) thuoc phan he Admin cua Phuong Vy: dung lai chinh entity/bang nay.
 */
@Entity
@Table(name = "shipping_carriers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShippingCarrier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    /** Phi ship cho 1 don hang (VND). */
    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal fee;

    /** Thoi gian giao du kien, vd "2 - 4 ngày". */
    @Column(name = "estimated_time", length = 50)
    private String estimatedTime;

    @Column(length = 255)
    private String description;

    @Builder.Default
    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
