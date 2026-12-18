package com.yumorus.wbh.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Thong tin thanh toan bo sung cho 1 don hang (Order goc khong co cot voucher / nha van chuyen / trang thai thanh toan).
 * Cac don tach theo shop trong cung 1 lan thanh toan dung chung txnRef (VNPAY thanh toan 1 lan cho tat ca).
 */
@Entity
@Table(name = "order_payments", indexes = @Index(name = "idx_order_payments_txn", columnList = "txn_ref"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, unique = true)
    private Order order;

    /** Ma giao dich chung cua lan thanh toan (gui sang VNPAY lam vnp_TxnRef). */
    @Column(name = "txn_ref", nullable = false, length = 40)
    private String txnRef;

    @Column(name = "payment_method", nullable = false, length = 20)
    private String paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 20)
    private PaymentStatus paymentStatus;

    @Column(name = "carrier_id")
    private Long carrierId;

    @Column(name = "carrier_name", length = 100)
    private String carrierName;

    /** Tong tien hang (chua tru giam gia, chua cong phi ship). */
    @Column(name = "subtotal", nullable = false, precision = 18, scale = 0)
    private BigDecimal subtotal;

    @Column(name = "voucher_code", length = 30)
    private String voucherCode;

    @Builder.Default
    @Column(name = "discount_amount", nullable = false, precision = 18, scale = 0)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    /** Ma giao dich phia VNPAY (vnp_TransactionNo). */
    @Column(name = "gateway_transaction_no", length = 50)
    private String gatewayTransactionNo;

    @Column(name = "gateway_response_code", length = 10)
    private String gatewayResponseCode;

    /** Ghi chu cua nguoi mua cho shop. */
    @Column(name = "note", length = 255)
    private String note;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
