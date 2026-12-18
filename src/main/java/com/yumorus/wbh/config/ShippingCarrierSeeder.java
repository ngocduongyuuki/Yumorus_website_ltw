package com.yumorus.wbh.config;

import com.yumorus.wbh.entity.ShippingCarrier;
import com.yumorus.wbh.repository.ShippingCarrierRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Tao 3 nha van chuyen mau CHI KHI bang shipping_carriers con trong (khong de du lieu Admin nhap sau nay).
 */
@Slf4j
@Component
@org.springframework.core.annotation.Order(210)
@RequiredArgsConstructor
public class ShippingCarrierSeeder implements ApplicationRunner {

    private final ShippingCarrierRepository carrierRepository;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (carrierRepository.count() > 0) {
            return;
        }
        carrierRepository.saveAll(List.of(
                ShippingCarrier.builder().name("Giao Hàng Tiết Kiệm").fee(new BigDecimal("25000"))
                        .estimatedTime("3 - 5 ngày").description("Tiết kiệm, phù hợp đơn không gấp").build(),
                ShippingCarrier.builder().name("Giao Hàng Nhanh").fee(new BigDecimal("32000"))
                        .estimatedTime("2 - 3 ngày").description("Giao nhanh toàn quốc").build(),
                ShippingCarrier.builder().name("Hỏa tốc 2H (nội thành)").fee(new BigDecimal("55000"))
                        .estimatedTime("Trong 2 giờ").description("Chỉ áp dụng nội thành TP.HCM, Hà Nội").build()));
        log.info("[ShippingCarrierSeeder] Đã tạo 3 nhà vận chuyển mẫu");
    }
}
