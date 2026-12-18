package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.ShippingCarrier;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ShippingCarrierRepository extends JpaRepository<ShippingCarrier, Long> {
    List<ShippingCarrier> findByActiveTrueOrderByFeeAscIdAsc();

    Optional<ShippingCarrier> findByIdAndActiveTrue(Long id);
}
