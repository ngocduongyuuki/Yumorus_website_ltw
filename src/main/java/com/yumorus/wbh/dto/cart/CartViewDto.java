package com.yumorus.wbh.dto.cart;

import java.math.BigDecimal;
import java.util.List;

/** Toan bo gio hang da nhom theo shop. */
public record CartViewDto(List<CartShopGroupDto> groups) {

    public boolean isEmpty() {
        return groups.isEmpty();
    }

    public int getLineCount() {
        return groups.stream().mapToInt(g -> g.getLines().size()).sum();
    }

    public int getQuantity() {
        return groups.stream().mapToInt(CartShopGroupDto::getQuantity).sum();
    }

    public BigDecimal getTotal() {
        return groups.stream().map(CartShopGroupDto::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Co dong het hang / vuot ton kho can nguoi mua xu ly. */
    public boolean isHasProblems() {
        return groups.stream().flatMap(g -> g.getLines().stream()).anyMatch(l -> !l.isCheckoutable());
    }
}
