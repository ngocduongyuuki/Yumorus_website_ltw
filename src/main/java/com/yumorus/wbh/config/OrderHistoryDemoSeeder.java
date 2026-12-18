package com.yumorus.wbh.config;

import com.yumorus.wbh.entity.*;
import com.yumorus.wbh.repository.AddressRepository;
import com.yumorus.wbh.repository.OrderPaymentRepository;
import com.yumorus.wbh.repository.OrderRepository;
import com.yumorus.wbh.repository.ProductRepository;
import com.yumorus.wbh.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Du lieu mau cho trang "Don mua": tao cho khach01 moi trang thai 1 don (Da xac nhan, Da lay hang, Dang giao,
 * Da huy, Giao that bai) + 1 don vua giao 2 ngay truoc (de test tra hang / danh gia).
 * Chi chay 1 lan: bo qua neu khach01 da co don CONFIRMED. Tat chung voi app.storefront-seed.enabled=false.
 */
@Slf4j
@Component
@org.springframework.core.annotation.Order(220)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.storefront-seed.enabled", havingValue = "true", matchIfMissing = true)
public class OrderHistoryDemoSeeder implements ApplicationRunner {

    private static final String EMAIL = "khach01@yumorus.local";

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderPaymentRepository paymentRepository;
    private final AddressRepository addressRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        User user = userRepository.findByEmail(EMAIL).orElse(null);
        if (user == null || orderRepository.findByUserIdOrderByDateOrderedDesc(user.getId()).stream()
                .anyMatch(o -> o.getOrderStatus() == OrderStatus.CONFIRMED)) {
            return;
        }
        Address addr = addressRepository.findFirstByUserIdAndDefaultAddressTrue(user.getId()).orElse(null);
        if (addr == null) {
            return;
        }
        List<Product> products = productRepository.findAll().stream()
                .filter(p -> p.getShop() != null && p.getShop().getStatus() == ShopStatus.ACTIVE)
                .filter(p -> p.getQuantity() != null && p.getQuantity() > 20)
                .limit(30).toList();
        if (products.size() < 7) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        create(user, addr, products.get(2), 1, OrderStatus.CONFIRMED, now.minusDays(1), null, "COD", PaymentStatus.UNPAID);
        create(user, addr, products.get(5), 2, OrderStatus.PICKED_UP, now.minusDays(2), null, "VNPAY", PaymentStatus.PAID);
        create(user, addr, products.get(8), 1, OrderStatus.DELIVERING, now.minusDays(3), null, "COD", PaymentStatus.UNPAID);
        Order c = create(user, addr, products.get(11), 1, OrderStatus.CANCELLED, now.minusDays(6), null, "COD", PaymentStatus.UNPAID);
        c.setCancelReason("Người mua hủy: Đổi ý, không muốn mua nữa");
        Order f = create(user, addr, products.get(14), 1, OrderStatus.FAILED, now.minusDays(9), null, "COD", PaymentStatus.UNPAID);
        f.setCancelReason("Giao thất bại: không liên lạc được người nhận");
        create(user, addr, products.get(17), 1, OrderStatus.DELIVERED, now.minusDays(4), now.minusDays(2), "COD", PaymentStatus.UNPAID);
        create(user, addr, products.get(20), 1, OrderStatus.DELIVERED, now.minusDays(5), now.minusDays(1), "VNPAY", PaymentStatus.PAID);
        log.info("[OrderHistoryDemoSeeder] Đã tạo 7 đơn mẫu nhiều trạng thái cho {}", EMAIL);
    }

    private Order create(User u, Address a, Product p, int qty, OrderStatus status, LocalDateTime ordered,
                         LocalDateTime completed, String method, PaymentStatus payStatus) {
        BigDecimal fee = new BigDecimal("30000");
        BigDecimal unit = p.getPriceAfterDiscount();
        BigDecimal subtotal = unit.multiply(BigDecimal.valueOf(qty));
        String[] name = split(a.getReceiverName());
        Order o = Order.builder().user(u).shop(p.getShop())
                .firstName(name[1]).lastName(name[0]).email(u.getEmail()).phone(a.getPhone())
                .address(a.getDetailAddress() + ", " + a.getWard() + ", " + a.getDistrict())
                .country("Việt Nam").province(a.getProvince()).shippingProvince(a.getProvince())
                .dateOrdered(ordered).completedDate(completed).shippingFee(fee).paymentMethod(method)
                .orderStatus(status).totalCost(subtotal.add(fee)).build();
        o.getOrderDetails().add(OrderDetail.builder().order(o).product(p).quantity(qty).unitPrice(unit)
                .discount(p.getDiscount() == null ? 0 : p.getDiscount()).build());
        Order saved = orderRepository.save(o);
        paymentRepository.save(OrderPayment.builder().order(saved).txnRef("SEED" + saved.getId())
                .paymentMethod(method).paymentStatus(payStatus).carrierName("Giao Hàng Nhanh").subtotal(subtotal)
                .paidAt(payStatus == PaymentStatus.PAID ? ordered : null).createdAt(ordered).build());
        return saved;
    }

    private static String[] split(String full) {
        String s = full == null ? "Khách" : full.trim();
        int i = s.indexOf(' ');
        return i < 0 ? new String[]{s, "."} : new String[]{s.substring(0, i), s.substring(i + 1)};
    }
}
