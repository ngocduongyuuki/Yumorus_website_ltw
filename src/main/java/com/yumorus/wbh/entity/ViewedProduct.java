package com.yumorus.wbh.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/** San pham User da xem (moi cap user-san pham 1 dong, cap nhat lan xem gan nhat). */
@Entity
@Table(name = "viewed_products", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_id", "product_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ViewedProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "viewed_at", nullable = false)
    private LocalDateTime viewedAt;

    @Builder.Default
    @Column(name = "view_count", nullable = false)
    private Integer viewCount = 1;
}
