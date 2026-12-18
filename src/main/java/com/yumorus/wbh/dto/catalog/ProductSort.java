package com.yumorus.wbh.dto.catalog;

/** Cac kieu sap xep san pham tren trang Guest/User. */
public enum ProductSort {
    NEWEST("Mới nhất"),
    BEST_SELLING("Bán chạy nhất"),
    TOP_RATED("Đánh giá cao nhất"),
    MOST_LIKED("Yêu thích nhiều nhất"),
    PRICE_ASC("Giá thấp → cao"),
    PRICE_DESC("Giá cao → thấp");

    private final String label;

    ProductSort(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
