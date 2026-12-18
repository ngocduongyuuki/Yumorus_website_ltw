package com.yumorus.wbh.repository;

import com.yumorus.wbh.entity.Voucher;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VoucherRepository extends JpaRepository<Voucher, Long> {

    List<Voucher> findByShopIdOrderByCreatedAtDesc(Long shopId);

    Optional<Voucher> findByIdAndShopId(Long id, Long shopId);

    Optional<Voucher> findByShopIdAndCodeIgnoreCase(Long shopId, String code);

    boolean existsByShopIdAndCodeIgnoreCase(Long shopId, String code);

    boolean existsByShopIdAndCodeIgnoreCaseAndIdNot(Long shopId, String code, Long id);
}
