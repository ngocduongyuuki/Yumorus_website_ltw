package com.yumorus.wbh.entity;

/** Trang thai thanh toan cua don hang (tach rieng khoi OrderStatus de khong sua enum goc). */
public enum PaymentStatus {
    UNPAID("Chưa thanh toán"),
    PENDING("Chờ thanh toán"),
    PAID("Đã thanh toán"),
    FAILED("Thanh toán thất bại"),
    REFUND_PENDING("Chờ hoàn tiền"),
    REFUNDED("Đã hoàn tiền");

    private final String label;

    PaymentStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
