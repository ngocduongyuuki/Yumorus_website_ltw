package com.yumorus.wbh.dto.cart;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

/** Mot dong trong gio hang (1 san pham). */
@Getter
@Builder
public class CartLineDto {
    private Long itemId;
    private Long productId;
    private String name;
    private String imageUrl;
    private BigDecimal unitPrice;      // gia sau giam
    private BigDecimal originalPrice;  // gia goc
    private int discount;
    private int quantity;
    private int stock;
    /** So luong toi da duoc dat cho dong nay = min(ton kho, gioi han moi san pham). */
    private int maxQuantity;
    /** false neu san pham het hang / shop ngung hoat dong -> khong duoc thanh toan. */
    private boolean available;
    /** Canh bao hien cho nguoi mua (vd: "Chi con 3 san pham"), null neu khong co. */
    private String warning;

    public BigDecimal getLineTotal() {
        return available ? unitPrice.multiply(BigDecimal.valueOf(quantity)) : BigDecimal.ZERO;
    }

    public boolean isOnSale() {
        return discount > 0;
    }

    /** Dong hop le de thanh toan: con hang va so luong khong vuot ton kho. */
    public boolean isCheckoutable() {
        return available && quantity >= 1 && quantity <= maxQuantity;
    }
}
