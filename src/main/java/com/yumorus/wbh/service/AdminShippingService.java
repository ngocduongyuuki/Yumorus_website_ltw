package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.form.ShippingCarrierForm;
import com.yumorus.wbh.dto.form.ShippingDiscountForm;
import com.yumorus.wbh.entity.*;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.OrderRepository;
import com.yumorus.wbh.repository.ShippingCarrierRepository;
import com.yumorus.wbh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;

@Service
@RequiredArgsConstructor
public class AdminShippingService {

    private final ShippingCarrierRepository carrierRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;

    // Lưu tạm trong bộ nhớ phiên chạy (chưa persist DB; cần nối vào CheckoutService nếu muốn áp dụng khi đặt hàng)
    private final AtomicReference<ShippingDiscountForm> platformDiscount =
            new AtomicReference<>(new ShippingDiscountForm());

    @Transactional(readOnly = true)
    public List<ShippingCarrier> findAllCarriers() {
        return carrierRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Transactional(readOnly = true)
    public ShippingCarrier findCarrierById(Long id) {
        return carrierRepository.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy nhà vận chuyển #" + id));
    }

    @Transactional
    public ShippingCarrier createCarrier(ShippingCarrierForm form) {
        ShippingCarrier carrier = ShippingCarrier.builder()
                .name(form.getName().trim())
                .fee(normalizeVnd(form.getFee()))
                .estimatedTime(blankToNull(form.getEstimatedTime()))
                .description(blankToNull(form.getDescription()))
                .active(form.isActive())
                .build();
        return carrierRepository.save(carrier);
    }

    @Transactional
    public ShippingCarrier updateCarrier(Long id, ShippingCarrierForm form) {
        ShippingCarrier carrier = findCarrierById(id);
        carrier.setName(form.getName().trim());
        carrier.setFee(normalizeVnd(form.getFee()));
        carrier.setEstimatedTime(blankToNull(form.getEstimatedTime()));
        carrier.setDescription(blankToNull(form.getDescription()));
        carrier.setActive(form.isActive());
        return carrierRepository.save(carrier);
    }

    @Transactional
    public ShippingCarrier toggleActive(Long id) {
        ShippingCarrier carrier = findCarrierById(id);
        carrier.setActive(!carrier.isActive());
        return carrierRepository.save(carrier);
    }

    @Transactional
    public void deleteCarrier(Long id) {
        ShippingCarrier carrier = findCarrierById(id);
        try {
            carrierRepository.delete(carrier);
            carrierRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new AppException(HttpStatus.CONFLICT,
                    "Không thể xóa nhà vận chuyển đang được sử dụng; hãy dùng chức năng Ẩn.");
        }
    }

    public ShippingDiscountForm getPlatformDiscount() {
        ShippingDiscountForm src = platformDiscount.get();
        ShippingDiscountForm copy = new ShippingDiscountForm();
        copy.setEnabled(src.isEnabled());
        copy.setDiscountPercent(clampPercent(src.getDiscountPercent()));
        copy.setMaxDiscountAmount(normalizeVnd(src.getMaxDiscountAmount()));
        copy.setMinOrderAmount(normalizeVnd(src.getMinOrderAmount()));
        return copy;
    }

    public void updatePlatformDiscount(ShippingDiscountForm form) {
        ShippingDiscountForm copy = new ShippingDiscountForm();
        copy.setEnabled(form.isEnabled());
        copy.setDiscountPercent(clampPercent(form.getDiscountPercent()));
        copy.setMaxDiscountAmount(normalizeVnd(form.getMaxDiscountAmount()));
        copy.setMinOrderAmount(normalizeVnd(form.getMinOrderAmount()));
        platformDiscount.set(copy);
    }

    public BigDecimal calculateDiscountedFee(BigDecimal baseFee, BigDecimal orderSubtotal) {
        if (baseFee == null) return BigDecimal.ZERO;
        BigDecimal normalizedBase = normalizeVnd(baseFee);
        ShippingDiscountForm cfg = platformDiscount.get();
        if (!cfg.isEnabled()) return normalizedBase;

        BigDecimal minOrder = normalizeVnd(cfg.getMinOrderAmount());
        if (orderSubtotal != null && orderSubtotal.compareTo(minOrder) < 0) {
            return normalizedBase;
        }

        BigDecimal percent = clampPercent(cfg.getDiscountPercent());
        BigDecimal discount = normalizedBase
                .multiply(percent)
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.DOWN);

        BigDecimal maxDiscount = normalizeVnd(cfg.getMaxDiscountAmount());
        if (maxDiscount.compareTo(BigDecimal.ZERO) > 0 && discount.compareTo(maxDiscount) > 0) {
            discount = maxDiscount;
        }

        BigDecimal result = normalizedBase.subtract(discount);
        return result.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : result;
    }

    @Transactional(readOnly = true)
    public List<User> findShippers() {
        return userRepository.findByRole(Role.SHIPPER);
    }

    @Transactional(readOnly = true)
    public Map<Long, String> buildShipperLabelMap(List<User> shippers) {
        Map<Long, String> map = new LinkedHashMap<>();
        if (shippers == null) return map;
        for (User s : shippers) {
            String name = (s.getFullName() != null && !s.getFullName().isBlank()) ? s.getFullName() : s.getEmail();
            map.put(s.getId(), name + " (" + s.getEmail() + ")");
        }
        return map;
    }

    @Transactional(readOnly = true)
    public List<Order> findOrdersForDispatch(OrderStatus statusFilter) {
        if (statusFilter != null) {
            return orderRepository.findByOrderStatusOrderByDateOrderedDesc(statusFilter);
        }
        return orderRepository.findAll().stream()
                .sorted(Comparator.comparing(
                        (Order o) -> o.getDateOrdered() != null ? o.getDateOrdered() : LocalDateTime.MIN)
                        .reversed())
                .toList();
    }

    @Transactional
    public Order assignShipper(Long orderId, Long shipperId) {
        if (shipperId == null) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng chọn Shipper để phân công");
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng #" + orderId));
        if (order.getOrderStatus() == OrderStatus.DELIVERED || order.getOrderStatus() == OrderStatus.CANCELLED) {
            throw new AppException(HttpStatus.BAD_REQUEST,
                    "Không thể phân công Shipper cho đơn đã giao hoặc đã hủy");
        }

        User shipper = userRepository.findById(shipperId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy Shipper #" + shipperId));
        if (shipper.getRole() != Role.SHIPPER) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Người dùng được chọn không có vai trò SHIPPER");
        }

        order.setShipperId(shipper.getId());
        if (order.getOrderStatus() == OrderStatus.PENDING) {
            order.setOrderStatus(OrderStatus.CONFIRMED);
        }
        Order saved = orderRepository.save(order);

        String province = saved.getProvince() != null ? saved.getProvince() : "";
        notificationService.sendToUser(
                shipper.getId(),
                "ORDER_ASSIGNED",
                "Đơn hàng mới được phân công #" + saved.getId(),
                "Bạn được giao đơn hàng tới " + province + ".",
                "/shipper/orders/" + saved.getId()
        );

        if (saved.getUser() != null) {
            String shipperName = (shipper.getFullName() != null && !shipper.getFullName().isBlank())
                    ? shipper.getFullName() : shipper.getEmail();
            notificationService.sendToUser(
                    saved.getUser().getId(),
                    "ORDER_STATUS",
                    "Đơn hàng #" + saved.getId() + " đã được phân công giao",
                    "Đơn hàng của bạn đang được chuẩn bị giao bởi " + shipperName + ".",
                    "/myorders"
            );
        }
        return saved;
    }

    private BigDecimal normalizeVnd(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) return BigDecimal.ZERO;
        return value.setScale(0, RoundingMode.DOWN);
    }

    private BigDecimal clampPercent(BigDecimal value) {
        if (value == null || value.compareTo(BigDecimal.ZERO) < 0) return BigDecimal.ZERO;
        if (value.compareTo(BigDecimal.valueOf(100)) > 0) return BigDecimal.valueOf(100);
        return value;
    }

    private String blankToNull(String val) {
        if (val == null || val.isBlank()) return null;
        return val.trim();
    }
}