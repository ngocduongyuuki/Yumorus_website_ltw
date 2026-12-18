package com.yumorus.wbh.dto.order;

import com.yumorus.wbh.entity.OrderStatus;

import java.util.List;

/** 6 tab "Don mua" theo de bai + tab Tat ca. */
public enum OrderTab {
    ALL("Tất cả", List.of()),
    NEW("Đơn hàng mới", List.of(OrderStatus.PENDING)),
    CONFIRMED("Đã xác nhận", List.of(OrderStatus.CONFIRMED)),
    SHIPPING("Đang giao", List.of(OrderStatus.PICKED_UP, OrderStatus.DELIVERING)),
    DELIVERED("Đã giao", List.of(OrderStatus.DELIVERED)),
    CANCELLED("Đã hủy", List.of(OrderStatus.CANCELLED, OrderStatus.FAILED)),
    RETURNED("Trả hàng - Hoàn tiền", List.of());

    private final String label;
    private final List<OrderStatus> statuses;

    OrderTab(String label, List<OrderStatus> statuses) {
        this.label = label;
        this.statuses = statuses;
    }

    public String getLabel() {
        return label;
    }

    public List<OrderStatus> getStatuses() {
        return statuses;
    }

    public static OrderTab parse(String s) {
        if (s == null || s.isBlank()) {
            return ALL;
        }
        try {
            return OrderTab.valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return ALL;
        }
    }
}
