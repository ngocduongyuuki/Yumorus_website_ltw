package com.yumorus.wbh.dto.form;

import com.yumorus.wbh.entity.Product;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductForm {

    private Long id;

    @NotBlank(message = "Tên sản phẩm không được để trống")
    @Size(max = 255, message = "Tối đa 255 ký tự")
    private String name;

    @NotNull(message = "Vui lòng chọn danh mục")
    private Long categoryId;

    @Size(max = 50, message = "SKU tối đa 50 ký tự")
    private String sku;

    @NotNull(message = "Giá không được để trống")
    @DecimalMin(value = "1000", message = "Giá tối thiểu 1.000đ")
    private BigDecimal price;

    @NotNull(message = "Giảm giá không được để trống")
    @Min(value = 0, message = "Giảm giá từ 0 đến 90%")
    @Max(value = 90, message = "Giảm giá từ 0 đến 90%")
    private Integer discount = 0;

    @NotNull(message = "Số lượng không được để trống")
    @Min(value = 0, message = "Số lượng không được âm")
    private Integer quantity = 0;

    private String description;

    /** Link anh co san (dung khi khong upload file). */
    @Size(max = 500)
    private String imageLocation;

    public static ProductForm from(Product p) {
        ProductForm f = new ProductForm();
        f.setId(p.getId());
        f.setName(p.getName());
        f.setCategoryId(p.getCategory() != null ? p.getCategory().getId() : null);
        f.setSku(p.getSku());
        f.setPrice(p.getPrice());
        f.setDiscount(p.getDiscount());
        f.setQuantity(p.getQuantity());
        f.setDescription(p.getDescription());
        f.setImageLocation(p.getImageLocation());
        return f;
    }
}
