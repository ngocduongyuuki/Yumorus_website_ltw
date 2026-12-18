package com.yumorus.wbh.dto.form;

import com.yumorus.wbh.entity.Shop;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ShopForm {

    @NotBlank(message = "Tên shop không được để trống")
    @Size(min = 3, max = 150, message = "Tên shop từ 3 đến 150 ký tự")
    private String name;

    @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
    private String description;

    @NotBlank(message = "Số điện thoại shop không được để trống")
    @Pattern(regexp = "^(0|\\+84)\\d{9,10}$", message = "Số điện thoại không hợp lệ")
    private String phone;

    @NotBlank(message = "Địa chỉ shop không được để trống")
    @Size(max = 255, message = "Tối đa 255 ký tự")
    private String address;

    public static ShopForm from(Shop s) {
        ShopForm f = new ShopForm();
        f.setName(s.getName());
        f.setDescription(s.getDescription());
        f.setPhone(s.getPhone());
        f.setAddress(s.getAddress());
        return f;
    }
}
