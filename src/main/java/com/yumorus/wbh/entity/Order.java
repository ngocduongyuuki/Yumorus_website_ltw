package com.yumorus.wbh.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    /** Shop xu ly don hang (moi don thuoc 1 shop; checkout tach don theo shop). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id")
    private Shop shop;

    @Column(name = "shipper_id")
    private Long shipperId;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 50)
    private String lastName;

    @Column(nullable = false, length = 100)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(nullable = false, length = 200)
    private String address;

    @Column(name = "address2", length = 200)
    private String address2;

    @Column(nullable = false, length = 100)
    private String country;

    @Column(nullable = false, length = 100)
    private String province;

    @Column(name = "postal_code", length = 10)
    private String postalCode;

    @Column(name = "date_ordered", nullable = false, updatable = false)
    private LocalDateTime dateOrdered;

    @Column(name = "total_cost", nullable = false, precision = 18, scale = 0)
    private BigDecimal totalCost;

    @Column(name = "shipping_fee", nullable = false, precision = 18, scale = 0)
    @Builder.Default
    private BigDecimal shippingFee = BigDecimal.ZERO;

    @Column(name = "payment_method", nullable = false, length = 50)
    @Builder.Default
    private String paymentMethod = "COD";

    @Column(name = "customer_tier", length = 20)
    @Builder.Default
    private String customerTier = "Regular";

    @Column(name = "customer_lat")
    private Double customerLat;

    @Column(name = "customer_lng")
    private Double customerLng;

    @Column(name = "shipping_province", length = 100)
    private String shippingProvince;

    @Column(name = "warehouse_location", length = 100)
    @Builder.Default
    private String warehouseLocation = "Cơ sở 1 - TP. Hồ Chí Minh";

    @Enumerated(EnumType.STRING)
    @Column(name = "order_status", nullable = false, length = 30)
    @Builder.Default
    private OrderStatus orderStatus = OrderStatus.PENDING;

    @Column(name = "completed_date")
    private LocalDateTime completedDate;

    @Column(name = "cancel_reason", length = 255)
    private String cancelReason;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<OrderDetail> orderDetails = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        if (this.dateOrdered == null) {
            this.dateOrdered = LocalDateTime.now();
        }
    }
}
