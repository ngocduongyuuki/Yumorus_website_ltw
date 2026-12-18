package com.yumorus.wbh.entity;

public enum ShopStatus {
    ACTIVE("Đang hoạt động"),
    SUSPENDED("Tạm khóa");

    private final String label;

    ShopStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
