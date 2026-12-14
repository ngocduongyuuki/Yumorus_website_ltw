package com.yumorus.wbh.service;

import com.yumorus.wbh.entity.OrderStatus;
import com.yumorus.wbh.repository.OrderRepository;
import com.yumorus.wbh.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.*;

/** Thong ke doanh thu Shop: chi tinh cac don DELIVERED (giao thanh cong). */
@Service
@RequiredArgsConstructor
public class VendorStatsService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final VendorOrderService vendorOrderService;

    public record MonthRevenue(String label, BigDecimal revenue, long orders, int percent) {}

    public record TopProduct(Long productId, String name, long quantity, BigDecimal revenue) {}

    public record Dashboard(BigDecimal totalRevenue, long deliveredOrders, long totalOrders, long productCount,
                            Map<OrderStatus, Long> statusCounts, List<MonthRevenue> monthly,
                            List<TopProduct> topProducts) {}

    @Transactional(readOnly = true)
    public Dashboard dashboard(Long shopId, int months) {
        Map<OrderStatus, Long> counts = vendorOrderService.countByStatus(shopId);
        long totalOrders = counts.values().stream().mapToLong(Long::longValue).sum();

        YearMonth start = YearMonth.now().minusMonths(months - 1L);
        Map<YearMonth, Object[]> byMonth = new HashMap<>();
        for (Object[] row : orderRepository.revenueByMonth(shopId, OrderStatus.DELIVERED, start.atDay(1).atStartOfDay())) {
            byMonth.put(YearMonth.of(((Number) row[0]).intValue(), ((Number) row[1]).intValue()), row);
        }
        BigDecimal max = byMonth.values().stream().map(r -> toDecimal(r[2]))
                .max(Comparator.naturalOrder()).orElse(BigDecimal.ZERO);

        List<MonthRevenue> monthly = new ArrayList<>();
        for (int i = 0; i < months; i++) {
            YearMonth ym = start.plusMonths(i);
            Object[] row = byMonth.get(ym);
            BigDecimal revenue = row == null ? BigDecimal.ZERO : toDecimal(row[2]);
            long orders = row == null ? 0 : ((Number) row[3]).longValue();
            int percent = max.signum() == 0 ? 0
                    : revenue.multiply(BigDecimal.valueOf(100)).divide(max, 0, RoundingMode.HALF_UP).intValue();
            monthly.add(new MonthRevenue(String.format("%02d/%d", ym.getMonthValue(), ym.getYear()), revenue, orders, percent));
        }

        List<TopProduct> top = orderRepository.topProducts(shopId, OrderStatus.DELIVERED, PageRequest.of(0, 5)).stream()
                .map(r -> new TopProduct((Long) r[0], (String) r[1], ((Number) r[2]).longValue(), toDecimal(r[3])))
                .toList();

        return new Dashboard(toDecimal(orderRepository.sumTotalByStatus(shopId, OrderStatus.DELIVERED)),
                counts.get(OrderStatus.DELIVERED), totalOrders, productRepository.countByShopId(shopId),
                counts, monthly, top);
    }

    private static BigDecimal toDecimal(Object value) {
        if (value == null) return BigDecimal.ZERO;
        return value instanceof BigDecimal b ? b : new BigDecimal(value.toString());
    }
}
