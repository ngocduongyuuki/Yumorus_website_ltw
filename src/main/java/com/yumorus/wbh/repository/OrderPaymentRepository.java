package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.OrderPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderPaymentRepository extends JpaRepository<OrderPayment, Long> {

    @Query("select op from OrderPayment op join fetch op.order o join fetch o.shop "
            + "where op.txnRef = :txnRef order by o.id")
    List<OrderPayment> findByTxnRefWithOrder(@Param("txnRef") String txnRef);

    Optional<OrderPayment> findByOrderId(Long orderId);

    List<OrderPayment> findByOrderIdIn(Collection<Long> orderIds);

    boolean existsByTxnRef(String txnRef);
}
