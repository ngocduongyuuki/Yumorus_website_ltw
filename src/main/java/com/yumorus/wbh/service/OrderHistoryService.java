package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.order.OrderTab;
import com.yumorus.wbh.entity.*;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** "Don mua" cua User: xem theo 6 trang thai, huy don, yeu cau tra hang - hoan tien. */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderHistoryService {

    public static final int PAGE_SIZE = 8;
    public static final int RETURN_DAYS = 7;
    public static final int VNPAY_TIMEOUT_MINUTES = 30;
    public static final List<String> CANCEL_REASONS = List.of(
            "Muốn thay đổi địa chỉ giao hàng", "Muốn thay đổi sản phẩm/số lượng", "Tìm thấy giá rẻ hơn ở chỗ khác",
            "Đổi ý, không muốn mua nữa", "Thủ tục thanh toán rắc rối", "Lý do khác");
    public static final List<String> RETURN_REASONS = List.of(
            "Hàng giả, hàng nhái", "Sản phẩm bị lỗi, hư hỏng, vỡ", "Giao sai sản phẩm/dung tích",
            "Thiếu sản phẩm", "Sản phẩm khác mô tả", "Lý do khác");

    private final MyOrderQueryRepository orderQueryRepository;
    private final OrderRepository orderRepository;
    private final OrderPaymentRepository paymentRepository;
    private final ReturnRequestRepository returnRepository;
    private final ReviewQueryRepository reviewQueryRepository;
    private final UserRepository userRepository;
    private final CheckoutService checkoutService;
    private final NotificationService notificationService;
    private final ReviewMediaService mediaService;

    /** Du lieu cho 1 don tren danh sach / chi tiet. */
    public record OrderView(Order order, OrderPayment payment, ReturnRequest returnRequest) {
        public PaymentStatus getPaymentStatus() {
            return payment == null ? PaymentStatus.UNPAID : payment.getPaymentStatus();
        }

        public String getPaymentMethod() {
            return payment == null ? order.getPaymentMethod() : payment.getPaymentMethod();
        }

        public boolean isAwaitingPayment() {
            return payment != null && "VNPAY".equals(payment.getPaymentMethod())
                    && payment.getPaymentStatus() == PaymentStatus.PENDING && order.getOrderStatus() == OrderStatus.PENDING;
        }

        public boolean isCancellable() {
            return order.getOrderStatus() == OrderStatus.PENDING && returnRequest == null;
        }

        public boolean isReturnable() {
            return order.getOrderStatus() == OrderStatus.DELIVERED && returnRequest == null
                    && !LocalDateTime.now().isAfter(returnDeadline(order));
        }

        public LocalDateTime getReturnDeadline() {
            return returnDeadline(order);
        }

        public java.math.BigDecimal getSubtotal() {
            return payment != null ? payment.getSubtotal()
                    : order.getTotalCost().subtract(order.getShippingFee() == null ? java.math.BigDecimal.ZERO : order.getShippingFee());
        }

        /** Dong thanh toan de hien thi, vd "COD · Đã thanh toán khi nhận hàng". */
        public String getPaymentText() {
            String method = getPaymentMethod() == null ? "COD" : getPaymentMethod();
            OrderStatus st = order.getOrderStatus();
            PaymentStatus ps = getPaymentStatus();
            String text;
            if (ps == PaymentStatus.UNPAID && !"COD".equalsIgnoreCase(method)) {
                // don online cu khong co ban ghi thanh toan
                text = (st == OrderStatus.CANCELLED || st == OrderStatus.FAILED) ? "Không thu tiền" : "Đã thanh toán";
            } else if (ps == PaymentStatus.UNPAID) {
                if (st == OrderStatus.DELIVERED) {
                    text = "Đã thanh toán khi nhận hàng";
                } else if (st == OrderStatus.CANCELLED || st == OrderStatus.FAILED) {
                    text = "Không thu tiền";
                } else {
                    text = "Thanh toán khi nhận hàng";
                }
            } else {
                text = ps.getLabel();
            }
            return method + " · " + text;
        }

        /** Nhan hien thi tren don: uu tien tra hang > cho thanh toan > trang thai don. */
        public String getStatusLabel() {
            if (returnRequest != null) {
                return "Trả hàng: " + returnRequest.getStatus().getLabel();
            }
            if (isAwaitingPayment()) {
                return "Chờ thanh toán VNPAY";
            }
            return order.getOrderStatus().getLabel();
        }
    }

    static LocalDateTime returnDeadline(Order o) {
        LocalDateTime base = o.getCompletedDate() != null ? o.getCompletedDate() : o.getDateOrdered();
        return base.plusDays(RETURN_DAYS);
    }

    // ------------------------------------------------------------------ Xem

    @Transactional
    public Page<OrderView> list(Long userId, OrderTab tab, int page) {
        expireStaleVnpay(userId);
        PageRequest pr = PageRequest.of(Math.max(0, Math.min(page, 10_000)), PAGE_SIZE);
        Page<Order> orders = switch (tab) {
            case ALL -> orderQueryRepository.findAllOfUser(userId, pr);
            case RETURNED -> orderQueryRepository.findReturned(userId, pr);
            default -> orderQueryRepository.findByStatuses(userId, tab.getStatuses(), pr);
        };
        List<Long> ids = orders.getContent().stream().map(Order::getId).toList();
        Map<Long, OrderPayment> pays = ids.isEmpty() ? Map.of() : paymentRepository.findByOrderIdIn(ids).stream()
                .collect(Collectors.toMap(p -> p.getOrder().getId(), Function.identity()));
        Map<Long, ReturnRequest> rets = ids.isEmpty() ? Map.of() : returnRepository.findByOrderIdIn(ids).stream()
                .collect(Collectors.toMap(r -> r.getOrder().getId(), Function.identity()));
        return orders.map(o -> new OrderView(o, pays.get(o.getId()), rets.get(o.getId())));
    }

    @Transactional(readOnly = true)
    public Map<OrderTab, Long> counts(Long userId) {
        Map<OrderStatus, Long> byStatus = new EnumMap<>(OrderStatus.class);
        for (Object[] row : orderQueryRepository.countByStatus(userId)) {
            byStatus.put((OrderStatus) row[0], (Long) row[1]);
        }
        long returned = orderQueryRepository.countReturned(userId);
        Map<OrderTab, Long> counts = new EnumMap<>(OrderTab.class);
        long all = returned;
        for (OrderTab t : OrderTab.values()) {
            if (t == OrderTab.ALL || t == OrderTab.RETURNED) {
                continue;
            }
            long c = t.getStatuses().stream().mapToLong(s -> byStatus.getOrDefault(s, 0L)).sum();
            counts.put(t, c);
            all += c;
        }
        counts.put(OrderTab.RETURNED, returned);
        counts.put(OrderTab.ALL, all);
        return counts;
    }

    @Transactional
    public OrderView detail(Long userId, Long orderId) {
        expireStaleVnpay(userId);
        Order o = requireOwned(userId, orderId);
        o.getOrderDetails().forEach(d -> d.getProduct().getName()); // nap san pham
        return new OrderView(o, paymentRepository.findByOrderId(orderId).orElse(null),
                returnRepository.findByOrderId(orderId).orElse(null));
    }

    /** San pham trong don ma nguoi dung da danh gia. */
    @Transactional(readOnly = true)
    public Set<Long> reviewedProductIds(Long userId, Order order) {
        List<Long> pids = order.getOrderDetails().stream().map(d -> d.getProduct().getId()).toList();
        return pids.isEmpty() ? Set.of() : new HashSet<>(reviewQueryRepository.findReviewedProductIds(userId, pids));
    }

    /** Id cac don DA GIAO (chua tra hang) con it nhat 1 san pham nguoi dung chua danh gia. */
    @Transactional(readOnly = true)
    public Set<Long> ordersAwaitingReview(Long userId, java.util.Collection<OrderView> views) {
        List<Order> delivered = views.stream().map(OrderView::order)
                .filter(o -> o.getOrderStatus() == OrderStatus.DELIVERED).toList();
        Set<Long> pids = new HashSet<>();
        delivered.forEach(o -> o.getOrderDetails().forEach(d -> pids.add(d.getProduct().getId())));
        if (pids.isEmpty()) {
            return Set.of();
        }
        Set<Long> reviewed = new HashSet<>(reviewQueryRepository.findReviewedProductIds(userId, pids));
        Set<Long> result = new HashSet<>();
        for (OrderView v : views) {
            Order o = v.order();
            if (o.getOrderStatus() == OrderStatus.DELIVERED && v.returnRequest() == null
                    && o.getOrderDetails().stream().anyMatch(d -> !reviewed.contains(d.getProduct().getId()))) {
                result.add(o.getId());
            }
        }
        return result;
    }

    // ------------------------------------------------------------------ Huy don

    @Transactional
    public void cancel(Long userId, Long orderId, String reason, String otherReason) {
        Order o = requireOwned(userId, orderId);
        if (o.getOrderStatus() != OrderStatus.PENDING) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Chỉ hủy được đơn đang chờ shop xác nhận. Đơn này: " + o.getOrderStatus().getLabel());
        }
        if (returnRepository.existsByOrderId(orderId)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Đơn đã có yêu cầu trả hàng");
        }
        String r = reason == null ? "" : reason.trim();
        if (!CANCEL_REASONS.contains(r)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng chọn lý do hủy đơn");
        }
        if ("Lý do khác".equals(r)) {
            String other = otherReason == null ? "" : otherReason.trim();
            if (other.length() < 10 || other.length() > 200) {
                throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng mô tả lý do khác (10 - 200 ký tự)");
            }
            r = "Khác: " + other;
        }
        checkoutService.cancelAndRestock(o, "Người mua hủy: " + r, false);
        paymentRepository.findByOrderId(orderId).ifPresent(p -> {
            if (p.getPaymentStatus() == PaymentStatus.PAID) {
                p.setPaymentStatus(PaymentStatus.REFUND_PENDING); // da tra VNPAY -> cho hoan tien
            } else if (p.getPaymentStatus() == PaymentStatus.PENDING) {
                p.setPaymentStatus(PaymentStatus.FAILED);
            }
            paymentRepository.save(p);
        });
        notifyShop(o, "ORDER_CANCELLED", "Đơn #" + o.getId() + " đã bị người mua hủy", "Lý do: " + r);
    }

    // ------------------------------------------------------------------ Tra hang - Hoan tien

    @Transactional
    public ReturnRequest requestReturn(Long userId, Long orderId, String reason, String description,
                                       List<MultipartFile> evidence) {
        Order o = requireOwned(userId, orderId);
        if (o.getOrderStatus() != OrderStatus.DELIVERED) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Chỉ yêu cầu trả hàng cho đơn đã giao thành công");
        }
        if (returnRepository.existsByOrderId(orderId)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Đơn này đã có yêu cầu trả hàng");
        }
        if (LocalDateTime.now().isAfter(returnDeadline(o))) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Đã quá " + RETURN_DAYS + " ngày kể từ khi nhận hàng, không thể trả hàng");
        }
        String r = reason == null ? "" : reason.trim();
        if (!RETURN_REASONS.contains(r)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng chọn lý do trả hàng");
        }
        String desc = description == null ? "" : description.trim().replaceAll("\\s+", " ");
        if (desc.length() < 20 || desc.length() > 1000) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Mô tả chi tiết từ 20 đến 1000 ký tự");
        }
        mediaService.validate(evidence);
        List<String> urls = mediaService.upload(evidence, "yumorus/returns");
        ReturnRequest rr = returnRepository.save(ReturnRequest.builder()
                .order(o)
                .user(userRepository.getReferenceById(userId))
                .reason(r)
                .description(desc)
                .evidenceUrls(urls.isEmpty() ? null : String.join(",", urls))
                .refundAmount(o.getTotalCost())
                .build());
        notifyShop(o, "RETURN_REQUEST", "Yêu cầu trả hàng đơn #" + o.getId(), "Lý do: " + r);
        return rr;
    }

    // ------------------------------------------------------------------ Tien ich

    /** Don VNPAY bo do qua 30 phut -> tu huy, hoan kho (khong can job chay nen). */
    @Transactional
    public void expireStaleVnpay(Long userId) {
        List<Order> stale = orderQueryRepository.findStaleUnpaid(userId, LocalDateTime.now().minusMinutes(VNPAY_TIMEOUT_MINUTES));
        for (Order o : stale) {
            checkoutService.cancelAndRestock(o, "Hết thời hạn thanh toán VNPAY (" + VNPAY_TIMEOUT_MINUTES + " phút)", false);
            paymentRepository.findByOrderId(o.getId()).ifPresent(p -> {
                p.setPaymentStatus(PaymentStatus.FAILED);
                paymentRepository.save(p);
            });
        }
    }

    private Order requireOwned(Long userId, Long orderId) {
        if (orderId == null) {
            throw new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng");
        }
        return orderQueryRepository.findOwned(orderId, userId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));
    }

    private void notifyShop(Order o, String type, String title, String message) {
        try {
            if (o.getShop() != null && o.getShop().getOwner() != null) {
                notificationService.sendToUser(o.getShop().getOwner().getId(), type, title, message, "/vendor/orders/" + o.getId());
            }
        } catch (RuntimeException e) {
            log.warn("Không gửi được thông báo cho shop: {}", e.getMessage());
        }
    }

    static boolean hasText(String s) {
        return StringUtils.hasText(s);
    }
}
