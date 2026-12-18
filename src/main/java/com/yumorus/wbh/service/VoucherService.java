package com.yumorus.wbh.service;

import com.yumorus.wbh.dto.form.VoucherForm;
import com.yumorus.wbh.entity.DiscountType;
import com.yumorus.wbh.entity.Shop;
import com.yumorus.wbh.entity.Voucher;
import com.yumorus.wbh.exception.AppException;
import com.yumorus.wbh.repository.VoucherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VoucherService {

    private final VoucherRepository voucherRepository;

    @Transactional(readOnly = true)
    public List<Voucher> list(Long shopId) {
        return voucherRepository.findByShopIdOrderByCreatedAtDesc(shopId);
    }

    @Transactional(readOnly = true)
    public Voucher get(Long shopId, Long voucherId) {
        return voucherRepository.findByIdAndShopId(voucherId, shopId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Không tìm thấy voucher"));
    }

    @Transactional
    public Voucher save(Shop shop, VoucherForm form) {
        String code = form.getCode().trim().toUpperCase();
        if (!form.getEndDate().isAfter(form.getStartDate())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Ngày kết thúc phải sau ngày bắt đầu");
        }
        if (form.getDiscountType() == DiscountType.PERCENT
                && form.getDiscountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Giảm theo % chỉ từ 1 đến 100");
        }
        boolean duplicated = form.getId() == null
                ? voucherRepository.existsByShopIdAndCodeIgnoreCase(shop.getId(), code)
                : voucherRepository.existsByShopIdAndCodeIgnoreCaseAndIdNot(shop.getId(), code, form.getId());
        if (duplicated) {
            throw new AppException(HttpStatus.CONFLICT, "Mã voucher đã tồn tại trong shop");
        }

        Voucher v = form.getId() == null ? new Voucher() : get(shop.getId(), form.getId());
        int used = v.getUsedCount() == null ? 0 : v.getUsedCount();
        if (form.getQuantity() < used) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Số lượng không được nhỏ hơn số lượt đã dùng (" + used + ")");
        }
        v.setShop(shop);
        v.setCode(code);
        v.setDescription(StringUtils.hasText(form.getDescription()) ? form.getDescription().trim() : null);
        v.setDiscountType(form.getDiscountType());
        v.setDiscountValue(form.getDiscountValue());
        v.setMinOrderValue(form.getMinOrderValue());
        v.setMaxDiscount(form.getDiscountType() == DiscountType.PERCENT ? form.getMaxDiscount() : null);
        v.setQuantity(form.getQuantity());
        v.setUsedCount(used);
        v.setStartDate(form.getStartDate());
        v.setEndDate(form.getEndDate());
        v.setActive(form.isActive());
        return voucherRepository.save(v);
    }

    @Transactional
    public void toggle(Long shopId, Long voucherId) {
        Voucher v = get(shopId, voucherId);
        v.setActive(!v.isActive());
        voucherRepository.save(v);
    }

    @Transactional
    public void delete(Long shopId, Long voucherId) {
        Voucher v = get(shopId, voucherId);
        if (v.getUsedCount() > 0) {
            throw new AppException(HttpStatus.CONFLICT, "Voucher đã được sử dụng, chỉ có thể tắt chứ không xóa");
        }
        voucherRepository.delete(v);
    }

    /**
     * Tinh so tien giam khi khach ap ma cho don cua shop (de module Checkout dung).
     * Goi markUsed(...) sau khi dat don thanh cong.
     */
    @Transactional(readOnly = true)
    public BigDecimal calculateDiscount(Long shopId, String code, BigDecimal orderSubtotal) {
        Voucher v = voucherRepository.findByShopIdAndCodeIgnoreCase(shopId, code == null ? "" : code.trim())
                .orElseThrow(() -> new AppException(HttpStatus.BAD_REQUEST, "Mã giảm giá không tồn tại"));
        if (!v.isUsable()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Mã giảm giá không khả dụng (" + v.getStatusLabel() + ")");
        }
        if (orderSubtotal.compareTo(v.getMinOrderValue()) < 0) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Đơn hàng chưa đạt giá trị tối thiểu để dùng mã");
        }
        BigDecimal discount = v.getDiscountType() == DiscountType.PERCENT
                ? orderSubtotal.multiply(v.getDiscountValue()).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP)
                : v.getDiscountValue();
        if (v.getMaxDiscount() != null && discount.compareTo(v.getMaxDiscount()) > 0) {
            discount = v.getMaxDiscount();
        }
        return discount.min(orderSubtotal);
    }

    @Transactional
    public void markUsed(Long shopId, String code) {
        voucherRepository.findByShopIdAndCodeIgnoreCase(shopId, code).ifPresent(v -> {
            v.setUsedCount(v.getUsedCount() + 1);
            voucherRepository.save(v);
        });
    }
}
