package com.yumorus.wbh.dto.form;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ShippingDiscountForm {

    private boolean enabled = false;

    @NotNull(message = "Phần trăm giảm không được để trống")
    @DecimalMin(value = "0", message = "Không được âm")
    @DecimalMax(value = "100", message = "Tối đa 100%")
    @Digits(integer = 3, fraction = 2, message = "Phần trăm giảm tối đa 2 chữ số thập phân")
    private BigDecimal discountPercent = BigDecimal.ZERO;

    @NotNull(message = "Giảm tối đa không được để trống")
    @DecimalMin(value = "0", message = "Không được âm")
    @Digits(integer = 15, fraction = 0, message = "Giảm tối đa phải là số nguyên VND")
    private BigDecimal maxDiscountAmount = BigDecimal.ZERO;

    @NotNull(message = "Đơn tối thiểu không được để trống")
    @DecimalMin(value = "0", message = "Không được âm")
    @Digits(integer = 15, fraction = 0, message = "Đơn tối thiểu phải là số nguyên VND")
    private BigDecimal minOrderAmount = BigDecimal.ZERO;
}