package com.yumorus.wbh.dto.cart;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

/** Nhom cac dong gio hang theo tung shop. */
@Getter
@Builder
public class CartShopGroupDto {
    private Long shopId;
    private String shopName;
    private String shopLogo;
    private List<CartLineDto> lines;

    public BigDecimal getSubtotal() {
        return lines.stream().filter(CartLineDto::isCheckoutable)
                .map(CartLineDto::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public int getQuantity() {
        return lines.stream().filter(CartLineDto::isCheckoutable).mapToInt(CartLineDto::getQuantity).sum();
    }
}
