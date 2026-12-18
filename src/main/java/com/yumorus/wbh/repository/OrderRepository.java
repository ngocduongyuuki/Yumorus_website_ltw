package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.Order;
import com.yumorus.wbh.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserIdOrderByDateOrderedDesc(Long userId);
    List<Order> findByShipperIdOrderByDateOrderedDesc(Long shipperId);
    List<Order> findByOrderStatusOrderByDateOrderedDesc(OrderStatus orderStatus);
    List<Order> findByShipperIdAndOrderStatusOrderByDateOrderedDesc(Long shipperId, OrderStatus orderStatus);

    // ----- Vendor (Shop) -----
    List<Order> findByShopIdOrderByDateOrderedDesc(Long shopId);

    List<Order> findByShopIdAndOrderStatusOrderByDateOrderedDesc(Long shopId, OrderStatus orderStatus);

    Optional<Order> findByIdAndShopId(Long id, Long shopId);

    @Query("select o.orderStatus, count(o) from Order o where o.shop.id = :shopId group by o.orderStatus")
    List<Object[]> countByStatus(@Param("shopId") Long shopId);

    @Query("select coalesce(sum(o.totalCost), 0) from Order o where o.shop.id = :shopId and o.orderStatus = :status")
    BigDecimal sumTotalByStatus(@Param("shopId") Long shopId, @Param("status") OrderStatus status);

    @Query("""
            select year(o.dateOrdered), month(o.dateOrdered), sum(o.totalCost), count(o)
            from Order o
            where o.shop.id = :shopId and o.orderStatus = :status and o.dateOrdered >= :from
            group by year(o.dateOrdered), month(o.dateOrdered)
            """)
    List<Object[]> revenueByMonth(@Param("shopId") Long shopId, @Param("status") OrderStatus status,
                                  @Param("from") LocalDateTime from);

    @Query("""
            select d.product.id, d.product.name, sum(d.quantity), sum(d.unitPrice * d.quantity)
            from OrderDetail d
            where d.order.shop.id = :shopId and d.order.orderStatus = :status
            group by d.product.id, d.product.name
            order by sum(d.quantity) desc
            """)
    List<Object[]> topProducts(@Param("shopId") Long shopId, @Param("status") OrderStatus status,
                               org.springframework.data.domain.Pageable pageable);
}
