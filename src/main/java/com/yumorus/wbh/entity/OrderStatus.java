package com.yumorus.wbh.entity;

/**
 * Trạng thái đơn hàng phục vụ quy trình xử lý và giao hàng (Shipper).
 */
public enum OrderStatus {
    PENDING("Chờ xác nhận"),
    CONFIRMED("Đã xác nhận"),
    PICKED_UP("Đã lấy hàng"),
    DELIVERING("Đang giao hàng"),
    DELIVERED("Đã giao thành công"),
    FAILED("Giao thất bại"),
    CANCELLED("Đã hủy");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
