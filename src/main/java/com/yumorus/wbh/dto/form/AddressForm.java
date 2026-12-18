package com.yumorus.wbh.dto.form;

import com.yumorus.wbh.entity.Address;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AddressForm {

    private Long id;

    @NotBlank(message = "Tên người nhận không được để trống")
    @Size(max = 100, message = "Tối đa 100 ký tự")
    private String receiverName;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^(0|\\+84)\\d{9,10}$", message = "Số điện thoại không hợp lệ")
    private String phone;

    @NotBlank(message = "Vui lòng nhập Tỉnh/Thành phố")
    @Size(max = 100)
    private String province;

    @NotBlank(message = "Vui lòng nhập Quận/Huyện")
    @Size(max = 100)
    private String district;

    @NotBlank(message = "Vui lòng nhập Phường/Xã")
    @Size(max = 100)
    private String ward;

    @NotBlank(message = "Vui lòng nhập số nhà, tên đường")
    @Size(max = 255, message = "Tối đa 255 ký tự")
    private String detailAddress;

    private boolean defaultAddress;

    public static AddressForm from(Address a) {
        AddressForm f = new AddressForm();
        f.setId(a.getId());
        f.setReceiverName(a.getReceiverName());
        f.setPhone(a.getPhone());
        f.setProvince(a.getProvince());
        f.setDistrict(a.getDistrict());
        f.setWard(a.getWard());
        f.setDetailAddress(a.getDetailAddress());
        f.setDefaultAddress(a.isDefaultAddress());
        return f;
    }
}
