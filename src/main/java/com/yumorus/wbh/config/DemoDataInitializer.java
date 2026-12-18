package com.yumorus.wbh.config;

import com.yumorus.wbh.entity.*;
import com.yumorus.wbh.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DU LIEU MAU de test giao dien Vendor (chi chay khi app.demo-data.enabled=true, KHONG bat tren server that).
 * Tao: danh muc, 1 khach hang, 1 vendor + shop, san pham va don hang o du 7 trang thai trong 6 thang.
 *   - vendor@yumorus.local / Vendor@123
 *   - customer@yumorus.local / Customer@123
 */
@Slf4j
@Component
@org.springframework.core.annotation.Order(100)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true")
public class DemoDataInitializer implements ApplicationRunner {

    private static final String VENDOR_EMAIL = "vendor@yumorus.local";

    private final UserRepository userRepository;
    private final ShopRepository shopRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userRepository.existsByEmail(VENDOR_EMAIL)) {
            return;
        }
        List<Category> categories = categoryRepository.findAll();
        if (categories.isEmpty()) {
            categories = categoryRepository.saveAll(List.of(
                    Category.builder().name("Nước hoa Nam").build(),
                    Category.builder().name("Nước hoa Nữ").build(),
                    Category.builder().name("Nước hoa Unisex").build()));
        }

        User customer = userRepository.save(User.builder().email("customer@yumorus.local")
                .password(passwordEncoder.encode("Customer@123")).fullName("Nguyễn Văn Khách")
                .phone("0901234567").role(Role.USER).enabled(true).build());
        User vendor = userRepository.save(User.builder().email(VENDOR_EMAIL)
                .password(passwordEncoder.encode("Vendor@123")).fullName("Trần Thị Bán")
                .phone("0907654321").role(Role.VENDOR).enabled(true).build());
        Shop shop = shopRepository.save(Shop.builder().owner(vendor).name("Hương Phố Perfume")
                .description("Chuyên nước hoa chính hãng Pháp, Ý - cam kết hoàn tiền nếu phát hiện hàng giả.")
                .phone("0907654321").address("123 Nguyễn Huệ, Quận 1, TP. Hồ Chí Minh").build());

        Object[][] items = {
                {"Dior Sauvage EDP 100ml", 0, "3200000", 10}, {"Chanel Coco Mademoiselle 100ml", 1, "3800000", 0},
                {"Le Labo Santal 33 50ml", 2, "5200000", 5}, {"YSL Libre EDP 90ml", 1, "3500000", 15},
                {"Tom Ford Oud Wood 50ml", 2, "6100000", 0}};
        List<Product> products = new java.util.ArrayList<>();
        for (Object[] it : items) {
            products.add(productRepository.save(Product.builder().shop(shop).category(categories.get(Math.min((int) it[1], categories.size() - 1)))
                    .name((String) it[0]).price(new BigDecimal((String) it[2])).discount((Integer) it[3])
                    .quantity(20).stockQuantity(20).sku("HP-" + (products.size() + 1))
                    .description("Sản phẩm mẫu để test giao diện Vendor.").build()));
        }

        OrderStatus[] statuses = {OrderStatus.PENDING, OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PICKED_UP,
                OrderStatus.DELIVERING, OrderStatus.FAILED, OrderStatus.CANCELLED};
        int n = 0;
        for (OrderStatus st : statuses) {
            createOrder(customer, shop, products.get(n % products.size()), 1 + n % 2, st, LocalDateTime.now().minusDays(n));
            n++;
        }
        for (int m = 0; m < 6; m++) { // don da giao trai deu 6 thang -> bieu do doanh thu
            for (int k = 0; k <= m % 3; k++) {
                createOrder(customer, shop, products.get((m + k) % products.size()), 1 + k, OrderStatus.DELIVERED,
                        LocalDateTime.now().minusMonths(m).minusDays(k));
            }
        }
        log.info("Đã tạo DỮ LIỆU MẪU: {} / Vendor@123, customer@yumorus.local / Customer@123", VENDOR_EMAIL);
    }

    private void createOrder(User customer, Shop shop, Product p, int qty, OrderStatus status, LocalDateTime date) {
        BigDecimal unit = p.getPriceAfterDiscount();
        BigDecimal fee = new BigDecimal("30000");
        Order order = Order.builder().user(customer).shop(shop).firstName("Khách").lastName("Nguyễn Văn")
                .email(customer.getEmail()).phone(customer.getPhone()).address("45 Lê Lợi, Phường Bến Nghé, Quận 1")
                .country("Việt Nam").province("TP. Hồ Chí Minh").dateOrdered(date)
                .totalCost(unit.multiply(BigDecimal.valueOf(qty)).add(fee)).shippingFee(fee).paymentMethod("COD")
                .orderStatus(status).completedDate(status == OrderStatus.DELIVERED ? date.plusDays(2) : null)
                .cancelReason(status == OrderStatus.CANCELLED ? "Khách đổi ý" : null).build();
        order.getOrderDetails().add(OrderDetail.builder().order(order).product(p).quantity(qty).unitPrice(unit).discount(p.getDiscount()).build());
        orderRepository.save(order);
    }
}
