package com.yumorus.wbh.entity;

/** Trang thai yeu cau Tra hang - Hoan tien. */
public enum ReturnStatus {
    REQUESTED("Chờ shop xử lý"),
    APPROVED("Shop đã chấp nhận, chờ hoàn tiền"),
    REFUNDED("Đã hoàn tiền"),
    REJECTED("Shop từ chối");

    private final String label;

    ReturnStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
