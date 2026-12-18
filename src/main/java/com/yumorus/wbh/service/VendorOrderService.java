package com.yumorus.wbh.service;

import com.yumorus.wbh.entity.Order;
import com.yumorus.wbh.entity.OrderDetail;
import com.yumorus.wbh.entity.OrderStatus;
import com.yumorus.wbh.entity.Product;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.OrderRepository;
import com.yumorus.wbh.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Vendor quan ly don hang cua shop theo 7 trang thai (OrderStatus).
 * Vendor duoc: Xac nhan (PENDING -> CONFIRMED) va Huy (PENDING/CONFIRMED -> CANCELLED).
 * Cac trang thai PICKED_UP -> DELIVERING -> DELIVERED/FAILED do Shipper cap nhat.
 */
@Service
@RequiredArgsConstructor
public class VendorOrderService {

    public static final Map<OrderStatus, List<OrderStatus>> VENDOR_TRANSITIONS = Map.of(
            OrderStatus.PENDING, List.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED),
            OrderStatus.CONFIRMED, List.of(OrderStatus.CANCELLED));

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final NotificationService notificationService;

    @Transactional(readOnly = true)
    public List<Order> list(Long shopId, OrderStatus status) {
        return status == null
                ? orderRepository.findByShopIdOrderByDateOrderedDesc(shopId)
                : orderRepository.findByShopIdAndOrderStatusOrderByDateOrderedDesc(shopId, status);
    }

    /** So don theo tung trang thai (du 7 trang thai, ke ca = 0). */
    @Transactional(readOnly = true)
    public Map<OrderStatus, Long> countByStatus(Long shopId) {
        Map<OrderStatus, Long> counts = new EnumMap<>(OrderStatus.class);
        for (OrderStatus s : OrderStatus.values()) counts.put(s, 0L);
        for (Object[] row : orderRepository.countByStatus(shopId)) {
            counts.put((OrderStatus) row[0], ((Number) row[1]).longValue());
        }
        return counts;
    }

    @Transactional(readOnly = true)
    public Order get(Long shopId, Long orderId) {
        Order order = orderRepository.findByIdAndShopId(orderId, shopId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng của shop"));
        order.getOrderDetails().forEach(d -> d.getProduct().getName()); // nap san chi tiet cho view
        return order;
    }

    @Transactional
    public Order updateStatus(Long shopId, Long orderId, OrderStatus target, String cancelReason) {
        Order order = orderRepository.findByIdAndShopId(orderId, shopId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng của shop"));
        OrderStatus current = order.getOrderStatus();
        if (!VENDOR_TRANSITIONS.getOrDefault(current, List.of()).contains(target)) {
            throw new AppException(HttpStatus.BAD_REQUEST,
                    "Không thể chuyển đơn từ \"" + current.getLabel() + "\" sang \"" + target.getLabel() + "\"");
        }
        if (target == OrderStatus.CANCELLED) {
            if (!StringUtils.hasText(cancelReason)) {
                throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng nhập lý do hủy đơn");
            }
            order.setCancelReason(cancelReason.trim());
            restock(order);
        }
        order.setOrderStatus(target);
        Order saved = orderRepository.save(order);

        if (order.getUser() != null) {
            notificationService.sendToUser(order.getUser().getId(), "ORDER_STATUS",
                    "Đơn hàng #" + order.getId() + ": " + target.getLabel(),
                    target == OrderStatus.CANCELLED ? "Lý do: " + order.getCancelReason()
                            : "Shop " + order.getShop().getName() + " đã cập nhật đơn hàng của bạn.",
                    "/myorders");
        }
        return saved;
    }

    /** Huy don -> hoan lai so luong ton kho. */
    private void restock(Order order) {
        for (OrderDetail d : order.getOrderDetails()) {
            Product p = d.getProduct();
            p.setQuantity((p.getQuantity() == null ? 0 : p.getQuantity()) + d.getQuantity());
            p.setStockQuantity((p.getStockQuantity() == null ? 0 : p.getStockQuantity()) + d.getQuantity());
            productRepository.save(p);
        }
    }
}
