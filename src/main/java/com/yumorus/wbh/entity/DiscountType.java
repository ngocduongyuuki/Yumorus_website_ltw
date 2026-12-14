package com.yumorus.wbh.entity;

public enum DiscountType {
    PERCENT("Giảm theo %"),
    FIXED("Giảm số tiền cố định");

    private final String label;

    DiscountType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
