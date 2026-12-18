package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.Order;
import com.yumorus.wbh.entity.OrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Truy van "Don mua" cua nguoi mua (bo sung, KHONG sua OrderRepository co san).
 * Don co yeu cau tra hang chi nam o tab "Tra hang - Hoan tien".
 */
public interface MyOrderQueryRepository extends JpaRepository<Order, Long> {

    @Query(value = "select o from Order o join fetch o.shop where o.user.id = :userId and o.orderStatus in :statuses "
            + "and not exists (select 1 from ReturnRequest r where r.order = o) order by o.dateOrdered desc, o.id desc",
            countQuery = "select count(o) from Order o where o.user.id = :userId and o.orderStatus in :statuses "
                    + "and not exists (select 1 from ReturnRequest r where r.order = o)")
    Page<Order> findByStatuses(@Param("userId") Long userId, @Param("statuses") Collection<OrderStatus> statuses,
                               Pageable pageable);

    @Query(value = "select o from Order o join fetch o.shop where o.user.id = :userId "
            + "and exists (select 1 from ReturnRequest r where r.order = o) order by o.dateOrdered desc, o.id desc",
            countQuery = "select count(o) from Order o where o.user.id = :userId "
                    + "and exists (select 1 from ReturnRequest r where r.order = o)")
    Page<Order> findReturned(@Param("userId") Long userId, Pageable pageable);

    @Query(value = "select o from Order o join fetch o.shop where o.user.id = :userId order by o.dateOrdered desc, o.id desc",
            countQuery = "select count(o) from Order o where o.user.id = :userId")
    Page<Order> findAllOfUser(@Param("userId") Long userId, Pageable pageable);

    @Query("select o.orderStatus, count(o) from Order o where o.user.id = :userId "
            + "and not exists (select 1 from ReturnRequest r where r.order = o) group by o.orderStatus")
    List<Object[]> countByStatus(@Param("userId") Long userId);

    @Query("select count(o) from Order o where o.user.id = :userId and exists (select 1 from ReturnRequest r where r.order = o)")
    long countReturned(@Param("userId") Long userId);

    @Query("select o from Order o join fetch o.shop s join fetch s.owner where o.id = :id and o.user.id = :userId")
    Optional<Order> findOwned(@Param("id") Long id, @Param("userId") Long userId);

    /** Don VNPAY chua thanh toan qua han (de tu huy). */
    @Query("select p.order from OrderPayment p where p.order.user.id = :userId and p.paymentMethod = 'VNPAY' "
            + "and p.paymentStatus = com.yumorus.wbh.entity.PaymentStatus.PENDING and p.createdAt < :before")
    List<Order> findStaleUnpaid(@Param("userId") Long userId, @Param("before") LocalDateTime before);

    /** San pham da mua + da giao cua nguoi dung (de kiem tra quyen danh gia). */
    @Query("select count(d) from OrderDetail d where d.order.id = :orderId and d.order.user.id = :userId "
            + "and d.product.id = :productId and d.order.orderStatus = com.yumorus.wbh.entity.OrderStatus.DELIVERED")
    long countDeliveredLine(@Param("userId") Long userId, @Param("orderId") Long orderId, @Param("productId") Long productId);
}
