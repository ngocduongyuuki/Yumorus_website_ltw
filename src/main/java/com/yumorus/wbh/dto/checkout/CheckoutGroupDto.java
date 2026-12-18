package com.yumorus.wbh.dto.checkout;

import com.yumorus.wbh.dto.cart.CartLineDto;
import com.yumorus.wbh.entity.Voucher;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

/** Mot don hang du kien (1 shop) tren trang Thanh toan. */
@Getter
@Builder
public class CheckoutGroupDto {
    private Long shopId;
    private String shopName;
    private List<CartLineDto> lines;
    private BigDecimal subtotal;
    /** Cac voucher dang dung duoc cua shop (goi y cho nguoi mua). */
    private List<Voucher> vouchers;
}
