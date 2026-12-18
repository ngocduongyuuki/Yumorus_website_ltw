package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.ReturnRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long> {
    Optional<ReturnRequest> findByOrderId(Long orderId);

    boolean existsByOrderId(Long orderId);

    List<ReturnRequest> findByOrderIdIn(Collection<Long> orderIds);
}
