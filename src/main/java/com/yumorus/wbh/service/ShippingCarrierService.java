package com.yumorus.wbh.service;

import com.yumorus.wbh.entity.ShippingCarrier;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.ShippingCarrierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Doc danh sach nha van chuyen cho trang Thanh toan (CRUD thuoc phan he Admin). */
@Service
@RequiredArgsConstructor
public class ShippingCarrierService {

    private final ShippingCarrierRepository carrierRepository;

    @Transactional(readOnly = true)
    public List<ShippingCarrier> activeCarriers() {
        return carrierRepository.findByActiveTrueOrderByFeeAscIdAsc();
    }

    @Transactional(readOnly = true)
    public ShippingCarrier requireActive(Long id) {
        if (id == null) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Vui lòng chọn nhà vận chuyển");
        }
        return carrierRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new AppException(HttpStatus.BAD_REQUEST, "Nhà vận chuyển không hợp lệ hoặc đã ngừng hoạt động"));
    }
}
