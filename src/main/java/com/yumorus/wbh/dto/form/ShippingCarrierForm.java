package com.yumorus.wbh.dto.form;

import com.yumorus.wbh.entity.ShippingCarrier;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ShippingCarrierForm {

    private Long id;

    @NotBlank(message = "Tên nhà vận chuyển không được để trống")
    @Size(max = 100, message = "Tên nhà vận chuyển tối đa 100 ký tự")
    private String name;

    @NotNull(message = "Phí vận chuyển không được để trống")
    @DecimalMin(value = "0", inclusive = true, message = "Phí vận chuyển không được âm")
    @Digits(integer = 15, fraction = 0, message = "Phí vận chuyển phải là số nguyên VND")
    private BigDecimal fee = BigDecimal.ZERO;

    @Size(max = 50, message = "Thời gian dự kiến tối đa 50 ký tự")
    private String estimatedTime;

    @Size(max = 255, message = "Mô tả tối đa 255 ký tự")
    private String description;

    private boolean active = true;

    public static ShippingCarrierForm from(ShippingCarrier carrier) {
        ShippingCarrierForm form = new ShippingCarrierForm();
        form.setId(carrier.getId());
        form.setName(carrier.getName());
        form.setFee(carrier.getFee() != null ? carrier.getFee() : BigDecimal.ZERO);
        form.setEstimatedTime(carrier.getEstimatedTime());
        form.setDescription(carrier.getDescription());
        form.setActive(carrier.isActive());
        return form;
    }
}