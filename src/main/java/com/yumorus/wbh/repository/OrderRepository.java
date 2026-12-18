package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.Order;
import com.yumorus.wbh.entity.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserIdOrderByDateOrderedDesc(Long userId);
    List<Order> findByShipperIdOrderByDateOrderedDesc(Long shipperId);
    List<Order> findByOrderStatusOrderByDateOrderedDesc(OrderStatus orderStatus);
    List<Order> findByShipperIdAndOrderStatusOrderByDateOrderedDesc(Long shipperId, OrderStatus orderStatus);
}
