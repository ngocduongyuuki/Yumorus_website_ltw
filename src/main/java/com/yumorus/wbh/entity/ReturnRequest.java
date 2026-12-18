package com.yumorus.wbh.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Yeu cau Tra hang - Hoan tien cua nguoi mua cho 1 don DA GIAO.
 * Tach rieng (khong them trang thai vao OrderStatus goc). Phia shop duyet/hoan tien thuoc phan he Vendor.
 */
@Entity
@Table(name = "return_requests")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReturnRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    /** Ly do chinh (chon tu danh sach). */
    @Column(nullable = false, length = 100)
    private String reason;

    @Column(nullable = false, columnDefinition = "NVARCHAR(1000)")
    private String description;

    /** Anh minh chung (URL Cloudinary, cach nhau dau phay). */
    @Column(name = "evidence_urls", columnDefinition = "NVARCHAR(MAX)")
    private String evidenceUrls;

    @Column(name = "refund_amount", nullable = false, precision = 18, scale = 0)
    private BigDecimal refundAmount;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false, length = 20)
    private ReturnStatus status = ReturnStatus.REQUESTED;

    /** Phan hoi cua shop (phan he Vendor ghi). */
    @Column(name = "shop_note", length = 500)
    private String shopNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        updatedAt = createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
