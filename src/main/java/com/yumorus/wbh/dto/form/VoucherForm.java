package com.yumorus.wbh.dto.form;

import com.yumorus.wbh.entity.DiscountType;
import com.yumorus.wbh.entity.Voucher;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class VoucherForm {

    private Long id;

    @NotBlank(message = "Mã voucher không được để trống")
    @Pattern(regexp = "^[A-Za-z0-9_-]{3,30}$", message = "Mã gồm 3-30 ký tự chữ, số, - hoặc _")
    private String code;

    @Size(max = 255, message = "Tối đa 255 ký tự")
    private String description;

    @NotNull(message = "Vui lòng chọn loại giảm giá")
    private DiscountType discountType = DiscountType.PERCENT;

    @NotNull(message = "Giá trị giảm không được để trống")
    @DecimalMin(value = "1", message = "Giá trị giảm phải lớn hơn 0")
    private BigDecimal discountValue;

    @NotNull(message = "Đơn tối thiểu không được để trống")
    @DecimalMin(value = "0", message = "Không được âm")
    private BigDecimal minOrderValue = BigDecimal.ZERO;

    @DecimalMin(value = "0", message = "Không được âm")
    private BigDecimal maxDiscount;

    @NotNull(message = "Số lượng không được để trống")
    @Min(value = 1, message = "Số lượng tối thiểu là 1")
    private Integer quantity;

    @NotNull(message = "Vui lòng chọn ngày bắt đầu")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime startDate;

    @NotNull(message = "Vui lòng chọn ngày kết thúc")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime endDate;

    private boolean active = true;

    public static VoucherForm from(Voucher v) {
        VoucherForm f = new VoucherForm();
        f.setId(v.getId());
        f.setCode(v.getCode());
        f.setDescription(v.getDescription());
        f.setDiscountType(v.getDiscountType());
        f.setDiscountValue(v.getDiscountValue());
        f.setMinOrderValue(v.getMinOrderValue());
        f.setMaxDiscount(v.getMaxDiscount());
        f.setQuantity(v.getQuantity());
        f.setStartDate(v.getStartDate());
        f.setEndDate(v.getEndDate());
        f.setActive(v.isActive());
        return f;
    }
}
